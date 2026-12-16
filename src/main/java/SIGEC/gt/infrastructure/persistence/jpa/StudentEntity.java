package SIGEC.gt.infrastructure.persistence.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Column;

@Entity
@Table(name = "students")
public class StudentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String carnet;

    @Column(nullable = false, length = 200)
    private String nombre;

    @Column(nullable = false, length = 320)
    private String correo;

    protected StudentEntity() { }

    public StudentEntity(String carnet, String nombre, String correo) {
        this.carnet = carnet;
        this.nombre = nombre;
        this.correo = correo;
    }

    public Long id() { return id; }
    public String carnet() { return carnet; }
    public String nombre() { return nombre; }
    public String correo() { return correo; }
}
