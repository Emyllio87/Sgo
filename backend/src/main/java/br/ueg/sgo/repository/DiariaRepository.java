package br.ueg.sgo.repository;

import br.ueg.sgo.model.Diaria;
import br.ueg.sgo.model.StatusDiaria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface DiariaRepository extends JpaRepository<Diaria, Long> {
    List<Diaria> findByFuncionarioIdAndStatusAndDataBetweenOrderByDataAsc(
            Long funcionarioId, StatusDiaria status, LocalDate inicio, LocalDate fim);
    List<Diaria> findByFuncionarioIdAndStatusInAndDataBetweenOrderByDataAsc(
            Long funcionarioId, Collection<StatusDiaria> status, LocalDate inicio, LocalDate fim);
    List<Diaria> findByFuncionarioIdAndStatusOrderByDataAsc(Long funcionarioId, StatusDiaria status);
    List<Diaria> findByObraIdAndStatusOrderByFuncionarioIdAscDataAsc(Long obraId, StatusDiaria status);
    List<Diaria> findByObraIdAndStatusAndDataBetweenOrderByFuncionarioIdAscDataAsc(
            Long obraId, StatusDiaria status, LocalDate inicio, LocalDate fim);
    List<Diaria> findByObraIdAndStatusInAndDataBetweenOrderByFuncionarioIdAscDataAsc(
            Long obraId, Collection<StatusDiaria> status, LocalDate inicio, LocalDate fim);
    List<Diaria> findByPagamentoId(Long pagamentoId);
    List<Diaria> findByPagamentoIdOrderByDataAsc(Long pagamentoId);
    boolean existsByFuncionarioIdAndData(Long funcionarioId, LocalDate data);
    boolean existsByFuncionarioIdAndDataAndIdNot(Long funcionarioId, LocalDate data, Long id);
}
