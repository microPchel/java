package com.example.roombooking.service;

import com.example.roombooking.dto.RoomDto;
import com.example.roombooking.enums.RoomStatus;
import com.example.roombooking.exception.NotFoundException;
import com.example.roombooking.mapper.RoomMapper;
import com.example.roombooking.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository repo;
    private final RoomMapper mapper;

    @Transactional
    public RoomDto create(RoomDto d) {
        return mapper.toDto(repo.save(mapper.toEntity(d)));
    }

    @Cacheable("rooms")
    public RoomDto get(Long id) {
        return mapper.toDto(repo.findById(id).orElseThrow(() -> new NotFoundException("Room not found")));
    }

    public Page<RoomDto> search(RoomStatus status, Integer minCapacity, String location, Pageable p) {
        return repo.search(status, minCapacity, location, p).map(mapper::toDto);
    }

    @Transactional
    @CacheEvict(value = "rooms", key = "#id")
    public RoomDto update(Long id, RoomDto d) {
        var r = repo.findById(id).orElseThrow(() -> new NotFoundException("Room not found"));
        mapper.update(r, d);
        return mapper.toDto(r);
    }

    @Transactional
    @CacheEvict(value = "rooms", key = "#id")
    public void delete(Long id) {
        if (!repo.existsById(id))
            throw new NotFoundException("Room not found");
        repo.deleteById(id);
    }
}