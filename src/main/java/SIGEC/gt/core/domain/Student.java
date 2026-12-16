package SIGEC.gt.core.domain;

public class Student {
    private final Long id;
    private final String carnet;
    private final String nombre;
    private final String correo;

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
}
