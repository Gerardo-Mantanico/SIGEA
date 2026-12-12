package SIGEC.gt;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AcademicApiIntegrationTests {
    @Autowired MockMvc mvc;

    @Test
    void registersAndAssignsCourseThenListsIt() throws Exception {
        String student = mvc.perform(post("/api/students").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"carnet\":\"A-100\",\"nombre\":\"Ana Pérez\",\"correo\":\"ana@example.com\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String studentId = com.jayway.jsonpath.JsonPath.read(student, "$.id").toString();

        String course = mvc.perform(post("/api/courses").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"MAT-1\",\"nombre\":\"Álgebra\",\"cupo\":1}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String courseId = com.jayway.jsonpath.JsonPath.read(course, "$.id").toString();

        mvc.perform(post("/api/students/" + studentId + "/courses").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":" + courseId + "}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/students/" + studentId + "/courses"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].codigo").value("MAT-1"));
        mvc.perform(post("/api/students/" + studentId + "/courses").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":" + courseId + "}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("COURSE_ALREADY_ASSIGNED"));
    }

    @Test
    void validatesInputAndMissingStudentWithUniformErrors() throws Exception {
        mvc.perform(post("/api/courses").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"BAD\",\"nombre\":\"Curso\",\"cupo\":0}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(get("/api/students/999999/courses"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("STUDENT_NOT_FOUND"));
    }
}
