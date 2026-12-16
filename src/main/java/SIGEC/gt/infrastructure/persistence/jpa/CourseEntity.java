package SIGEC.gt.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "courses")
public class CourseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String codigo;

    @Column(nullable = false, length = 200)
    private String nombre;

    @Column(name = "cupo_total", nullable = false)
    private int cupoTotal;

    @Column(name = "cupos_disponibles", nullable = false)
    private int cuposDisponibles;

    protected CourseEntity() { }

    public CourseEntity(String codigo, String nombre, int cupoTotal) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.cupoTotal = cupoTotal;
        this.cuposDisponibles = cupoTotal;
    }

    public Long id() { return id; }
    public String codigo() { return codigo; }
    public String nombre() { return nombre; }
    public int cupoTotal() { return cupoTotal; }
    public int cuposDisponibles() { return cuposDisponibles; }
}
