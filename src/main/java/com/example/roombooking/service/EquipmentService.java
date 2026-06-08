package com.example.roombooking.service;

import com.example.roombooking.dto.EquipmentDto;
import com.example.roombooking.exception.NotFoundException;
import com.example.roombooking.mapper.EquipmentMapper;
import com.example.roombooking.repository.EquipmentRepository;
import com.example.roombooking.util.SafePageableFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class EquipmentService {
    private static final Set<String> EQUIPMENT_SORT_FIELDS = Set.of("id", "name", "description");

    private final EquipmentRepository repo;
    private final EquipmentMapper mapper;

    @Transactional
    @CacheEvict(value = "equipment", allEntries = true)
    public EquipmentDto create(EquipmentDto dto) {
        return mapper.toDto(repo.save(mapper.toEntity(dto)));
    }

    @Cacheable(value = "equipment", key = "#id")
    public EquipmentDto get(Long id) {
        return mapper.toDto(repo.findById(id).orElseThrow(() -> new NotFoundException("Equipment not found")));
    }

    public Page<EquipmentDto> list(Pageable pageable) {
        Pageable safePageable = SafePageableFactory.create(pageable, EQUIPMENT_SORT_FIELDS, "id");
        return repo.findAll(safePageable).map(mapper::toDto);
    }

    @Transactional
    @CacheEvict(value = "equipment", key = "#id")
    public EquipmentDto update(Long id, EquipmentDto dto) {
        var equipment = repo.findById(id).orElseThrow(() -> new NotFoundException("Equipment not found"));
        mapper.update(equipment, dto);
        return mapper.toDto(equipment);
    }

    @Transactional
    @CacheEvict(value = "equipment", key = "#id")
    public void delete(Long id) {
        if (!repo.existsById(id)) {
            throw new NotFoundException("Equipment not found");
        }
        repo.deleteById(id);
    }
}
