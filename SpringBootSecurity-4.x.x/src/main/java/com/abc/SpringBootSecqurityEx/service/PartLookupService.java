package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.entity.Part;
import com.abc.SpringBootSecqurityEx.repository.PartRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PartLookupService {
    private final PartRepository parts;

    public PartLookupService(PartRepository parts) {
        this.parts = parts;
    }

    @Transactional(readOnly = true)
    public Part requireByCode(String partCode) {
        String normalized = partCode == null ? "" : partCode.trim();
        return parts.findByPartCodeIgnoreCase(normalized)
                .orElseThrow(() -> new EntityNotFoundException("Part not found: " + normalized));
    }
}
