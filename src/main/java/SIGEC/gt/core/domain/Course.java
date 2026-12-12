package SIGEC.gt.core.domain;

public class Course {
    private final Long id;
    private final String codigo;
    private final String nombre;
    private final int cupo;
    private int enrolled;

    public Course(Long id, String codigo, String nombre, int cupo) {
        this.id = id;
        this.codigo = codigo;
        this.nombre = nombre;
        this.cupo = cupo;
    }

    public Long id() { return id; }
    public String codigo() { return codigo; }
    public String nombre() { return nombre; }
    public int cupo() { return cupo; }
    public int enrolled() { return enrolled; }
    public boolean hasCapacity() { return enrolled < cupo; }
    public void reserveSeat() { enrolled++; }
}
