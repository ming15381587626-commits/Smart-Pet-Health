package com.smartpet.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartpet.domain.Pet;
import com.smartpet.domain.RecordType;
import com.smartpet.domain.Species;
import com.smartpet.repository.HealthRecordRepository;
import com.smartpet.repository.PetRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

/** 按宠物查阅档案（只读）单元测试：不依赖数据库，验证只读、空结果和空记录列表。 */
@ExtendWith(MockitoExtension.class)
class PetArchiveQueryTest {

    private static final Long PET_ID = 10L;

    @Mock
    private PetRepository petRepository;
    @Mock
    private HealthRecordRepository healthRecordRepository;

    private PetArchiveQuery query;

    @BeforeEach
    void setUp() {
        PetArchiveService service = new PetArchiveService(petRepository, healthRecordRepository);
        query = new PetArchiveQuery(petRepository, service);
    }

    @Test
    void findByPetId_success() {
        Pet pet = new Pet(1L, "旺财", Species.DOG, "柯基", "公", LocalDate.of(2022, 5, 1), "活泼");
        ReflectionTestUtils.setField(pet, "id", PET_ID);
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(pet));
        when(healthRecordRepository.findByPetIdOrderByOccurredOnAsc(PET_ID)).thenReturn(java.util.List.of());

        PetArchiveView view = query.findByPetId(PET_ID).orElseThrow();

        assertEquals(PET_ID, view.id());
        assertEquals("旺财", view.name());
        assertEquals("狗", view.species());
    }

    @Test
    void findByPetId_noRecords() {
        Pet pet = new Pet(1L, "咪咪", Species.CAT, "英短", "母", null, null);
        ReflectionTestUtils.setField(pet, "id", PET_ID);
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(pet));
        when(healthRecordRepository.findByPetIdOrderByOccurredOnAsc(PET_ID)).thenReturn(java.util.List.of());

        PetArchiveView view = query.findByPetId(PET_ID).orElseThrow();

        assertTrue(view.records().isEmpty());
        assertEquals("咪咪", view.name());
    }

    @Test
    void findByPetId_notFound() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.empty());

        Optional<PetArchiveView> result = assertDoesNotThrow(() -> query.findByPetId(PET_ID));

        assertTrue(result.isEmpty());
    }

    @Test
    void findByPetId_nullId() {
        assertTrue(query.findByPetId(null).isEmpty());
        verify(petRepository, never()).findById(any());
    }

    @Test
    void findByPetId_readOnly() {
        Pet pet = new Pet(1L, "旺财", Species.DOG, null, null, null, null);
        ReflectionTestUtils.setField(pet, "id", PET_ID);
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(pet));
        when(healthRecordRepository.findByPetIdOrderByOccurredOnAsc(PET_ID)).thenReturn(java.util.List.of());

        query.findByPetId(PET_ID);

        verify(petRepository, never()).save(any());
        verify(petRepository, never()).delete(any());
        verify(healthRecordRepository, never()).save(any());
        verify(healthRecordRepository, never()).delete(any());
    }
}
