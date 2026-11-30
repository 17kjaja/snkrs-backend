package cl.duoc.snkrs.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.duoc.snkrs.model.DetalleBoleta;

public interface DetalleBoletaRepository extends JpaRepository<DetalleBoleta, Long> {

    boolean existsByProductoId(Long productoId);
}
