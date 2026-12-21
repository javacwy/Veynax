package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.entity.RequisitionSequence;
import com.abc.SpringBootSecqurityEx.repository.RequisitionSequenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Generates official requisition numbers (PR-YYYY-NNNNNN).
 *
 * The single sequence row is locked for update, so concurrent creates can
 * never receive the same number.
 */
@Service
public class RequisitionNumberService {
    private final RequisitionSequenceRepository sequenceRepository;

    public RequisitionNumberService(RequisitionSequenceRepository sequenceRepository) {
        this.sequenceRepository = sequenceRepository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public String nextNumber() {
        RequisitionSequence sequence = sequenceRepository
                .findByIdForUpdate(RequisitionSequence.SINGLETON_ID)
                .orElseThrow(() -> new IllegalStateException(
                        "Requisition number sequence is not initialized"));
        long value = sequence.getNextValue();
        sequence.setNextValue(value + 1);
        sequenceRepository.save(sequence);
        return "PR-%d-%06d".formatted(LocalDate.now().getYear(), value);
    }
}
