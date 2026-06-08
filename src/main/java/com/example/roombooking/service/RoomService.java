package com.example.roombooking.service;

import com.example.roombooking.dto.RoomDto;
import com.example.roombooking.enums.RoomStatus;
import com.example.roombooking.exception.NotFoundException;
import com.example.roombooking.mapper.RoomMapper;
import com.example.roombooking.repository.RoomRepository;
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
public class RoomService {
    private static final Set<String> ROOM_SORT_FIELDS = Set.of("id", "name", "capacity", "location", "status");

    private final RoomRepository repo;
    private final RoomMapper mapper;

    @Transactional
    @CacheEvict(value = "rooms", allEntries = true)
    public RoomDto create(RoomDto dto) {
        return mapper.toDto(repo.save(mapper.toEntity(dto)));
    }

    @Cacheable(value = "rooms", key = "#id")
    public RoomDto get(Long id) {
        return mapper.toDto(repo.findById(id).orElseThrow(() -> new NotFoundException("Room not found")));
    }

    public Page<RoomDto> search(RoomStatus status, Integer minCapacity, String location, Pageable pageable) {
        Pageable safePageable = SafePageableFactory.create(pageable, ROOM_SORT_FIELDS, "id");
        return repo.search(status, minCapacity, location, safePageable).map(mapper::toDto);
    }

    @Transactional
    @CacheEvict(value = "rooms", key = "#id")
    public RoomDto update(Long id, RoomDto dto) {
        var room = repo.findById(id).orElseThrow(() -> new NotFoundException("Room not found"));
        mapper.update(room, dto);
        return mapper.toDto(room);
    }

    @Transactional
    @CacheEvict(value = "rooms", key = "#id")
    public void delete(Long id) {
        if (!repo.existsById(id)) {
            throw new NotFoundException("Room not found");
        }
        repo.deleteById(id);
    }
}
