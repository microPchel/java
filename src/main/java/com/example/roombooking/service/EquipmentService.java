package com.example.roombooking.service;

import com.example.roombooking.dto.EquipmentDto;
import com.example.roombooking.exception.NotFoundException;
import com.example.roombooking.mapper.EquipmentMapper;
import com.example.roombooking.repository.EquipmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EquipmentService {

    private final EquipmentRepository repo;
    private final EquipmentMapper mapper;

    @Transactional
    public EquipmentDto create(EquipmentDto d) {
        return mapper.toDto(repo.save(mapper.toEntity(d)));
    }

    public EquipmentDto get(Long id) {
        return mapper.toDto(repo.findById(id).orElseThrow(() -> new NotFoundException("Equipment not found")));
    }

    public Page<EquipmentDto> list(Pageable p) {
        return repo.findAll(p).map(mapper::toDto);
    }

    @Transactional
    public EquipmentDto update(Long id, EquipmentDto d) {
        var e = repo.findById(id).orElseThrow(() -> new NotFoundException("Equipment not found"));
        mapper.update(e, d);
        return mapper.toDto(e);
    }

    @Transactional
    public void delete(Long id) {
        if (!repo.existsById(id))
            throw new NotFoundException("Equipment not found");
        repo.deleteById(id);
    }
}