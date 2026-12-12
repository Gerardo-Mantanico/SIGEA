package SIGEC.gt.core.domain;

import java.util.HashSet;
import java.util.Set;

public class Student {
    private final Long id;
    private final String carnet;
    private final String nombre;
    private final String correo;
    private final Set<Long> courseIds = new HashSet<>();

    public Student(Long id, String carnet, String nombre, String correo) {
        this.id = id;
        this.carnet = carnet;
        this.nombre = nombre;
        this.correo = correo;
    }

    public Long id() { return id; }
    public String carnet() { return carnet; }
    public String nombre() { return nombre; }
    public String correo() { return correo; }
    public Set<Long> courseIds() { return Set.copyOf(courseIds); }
    public boolean hasCourse(Long courseId) { return courseIds.contains(courseId); }
    public void enroll(Long courseId) { courseIds.add(courseId); }
}
