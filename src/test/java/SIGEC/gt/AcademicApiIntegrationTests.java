package SIGEC.gt;

import SIGEC.gt.core.application.AcademicService;
import SIGEC.gt.core.application.AssignCourseCommand;
import SIGEC.gt.core.application.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(statements = "TRUNCATE TABLE course_assignments, students, courses RESTART IDENTITY CASCADE",
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class AcademicApiIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired AcademicService service;
    @Autowired JdbcTemplate jdbcTemplate;
    private String token;

    @BeforeEach
    void login() throws Exception {
        token = TestTokens.login(mvc, TestTokens.ADMIN, TestTokens.ADMIN_PASSWORD);
    }

    @Test
    void registersAndAssignsCourseThenListsIt() throws Exception {
        String student = mvc.perform(post("/api/students").with(TestTokens.bearer(token)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"carnet\":\"A-100\",\"nombre\":\"Ana Pérez\",\"correo\":\"ana@example.com\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String studentId = com.jayway.jsonpath.JsonPath.read(student, "$.id").toString();

        String course = mvc.perform(post("/api/courses").with(TestTokens.bearer(token)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"MAT-1\",\"nombre\":\"Álgebra\",\"cupo\":1}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String courseId = com.jayway.jsonpath.JsonPath.read(course, "$.id").toString();

        mvc.perform(post("/api/students/" + studentId + "/courses").with(TestTokens.bearer(token)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":" + courseId + "}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/students/" + studentId + "/courses").with(TestTokens.bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].codigo").value("MAT-1"));
        mvc.perform(post("/api/students/" + studentId + "/courses").with(TestTokens.bearer(token)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":" + courseId + "}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("COURSE_ALREADY_ASSIGNED"));
    }

    @Test
    void validatesInputAndMissingStudentWithUniformErrors() throws Exception {
        mvc.perform(post("/api/courses").with(TestTokens.bearer(token)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"BAD\",\"nombre\":\"Curso\",\"cupo\":0}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(get("/api/students/999999/courses").with(TestTokens.bearer(token)))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("STUDENT_NOT_FOUND"));
    }

    @Test
    void rejectsDuplicateCarnetWithStableBusinessCode() throws Exception {
        String request = "{\"carnet\":\"A-150\",\"nombre\":\"Ana\",\"correo\":\"ana150@example.com\"}";
        mvc.perform(post("/api/students").with(TestTokens.bearer(token)).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/students").with(TestTokens.bearer(token)).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_CARNET"));
    }

    @Test
    void listsAssignedStudentsByAssignmentDate() throws Exception {
        String student = mvc.perform(post("/api/students").with(TestTokens.bearer(token)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"carnet\":\"A-200\",\"nombre\":\"Luis\",\"correo\":\"luis@example.com\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String studentId = com.jayway.jsonpath.JsonPath.read(student, "$.id").toString();
        String course = mvc.perform(post("/api/courses").with(TestTokens.bearer(token)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"HIS-1\",\"nombre\":\"Historia\",\"cupo\":1}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String courseId = com.jayway.jsonpath.JsonPath.read(course, "$.id").toString();

        mvc.perform(post("/api/students/" + studentId + "/courses").with(TestTokens.bearer(token)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":" + courseId + "}"))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/courses/HIS-1/students").with(TestTokens.bearer(token))
                        .param("from", "2000-01-01T00:00:00Z")
                        .param("to", "2100-01-01T00:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].carnet").value("A-200"))
                .andExpect(jsonPath("$[0].assignedAt").exists());
    }

    @Test
    void onlyOneConcurrentAssignmentCanConsumeTheLastSeat() throws Exception {
        var first = service.registerStudent("A-301", "Ana", "ana301@example.com");
        var second = service.registerStudent("A-302", "Beto", "beto302@example.com");
        var course = service.registerCourse("CON-1", "Concurrente", 1);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<Future<Boolean>> results = List.of(
                    executor.submit(() -> assignConcurrently(ready, start, first.id(), course.id())),
                    executor.submit(() -> assignConcurrently(ready, start, second.id(), course.id())));
            ready.await();
            start.countDown();
            long successes = results.stream().filter(this::successful).count();
            assertEquals(1, successes);
            assertEquals(1, jdbcTemplate.queryForObject(
                    "select count(*) from course_assignments where course_id = ?", Integer.class, course.id()));
            assertEquals(0, jdbcTemplate.queryForObject(
                    "select cupos_disponibles from courses where id = ?", Integer.class, course.id()));
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void fullCourseLeavesNoPartialAssignment() {
        var first = service.registerStudent("A-401", "Ana", "ana401@example.com");
        var second = service.registerStudent("A-402", "Beto", "beto402@example.com");
        var course = service.registerCourse("FULL-1", "Lleno", 1);

        service.assignCourse(new AssignCourseCommand(first.id(), course.id()));

        BusinessException exception = org.junit.jupiter.api.Assertions.assertThrows(BusinessException.class,
                () -> service.assignCourse(new AssignCourseCommand(second.id(), course.id())));
        assertEquals("COURSE_FULL", exception.code());
        assertEquals(1, jdbcTemplate.queryForObject(
                "select count(*) from course_assignments where course_id = ?", Integer.class, course.id()));
        assertEquals(0, jdbcTemplate.queryForObject(
                "select cupos_disponibles from courses where id = ?", Integer.class, course.id()));
    }

    private boolean assignConcurrently(CountDownLatch ready, CountDownLatch start, Long studentId, Long courseId)
            throws Exception {
        ready.countDown();
        start.await();
        try {
            service.assignCourse(new AssignCourseCommand(studentId, courseId));
            return true;
        } catch (RuntimeException exception) {
            return false;
        }
    }

    private boolean successful(Future<Boolean> result) {
        try {
            return result.get();
        } catch (Exception exception) {
            return false;
        }
    }
}
