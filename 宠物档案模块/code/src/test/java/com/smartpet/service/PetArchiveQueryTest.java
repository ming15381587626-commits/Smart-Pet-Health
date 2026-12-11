package com.smartpet.service;

import com.smartpet.domain.HealthRecord;
import com.smartpet.domain.Pet;
import com.smartpet.repository.HealthRecordRepository;
import com.smartpet.repository.PetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 按宠物查阅档案（只读）单元测试：不依赖数据库。
 * 重点验证：无档案返回空 Optional、无记录仍返回档案、全程无写入。
 */
@ExtendWith(MockitoExtension.class)
class PetArchiveQueryTest {

    private static final Long PET_ID = 10L;

    @Mock PetRepository petRepository;
    @Mock HealthRecordRepository healthRecordRepository;

    PetArchiveQuery query;

    @BeforeEach
    void setUp() {
        query = new PetArchiveQuery(petRepository, healthRecordRepository);
    }

    @Test
    @DisplayName("查阅-01 有该宠物时返回档案基本资料")
    void findByPetId_success() {
        Pet pet = new Pet(1L, "旺财", "狗", "柯基", "公", LocalDate.of(2022, 5, 1), "活泼");
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(pet));
        when(healthRecordRepository.findByPetIdOrderByOccurredOnAsc(PET_ID)).thenReturn(List.of());

        PetArchiveView view = query.findByPetId(PET_ID).orElseThrow();

        assertEquals(PET_ID, view.id());
        assertEquals("旺财", view.name());
        assertEquals("狗", view.species());
    }

    @Test
    @DisplayName("查阅-02 没有记录时列表为空，档案仍然返回")
    void findByPetId_noRecords() {
        Pet pet = new Pet(1L, "咪咪", "猫", "英短", "母", null, null);
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(pet));
        when(healthRecordRepository.findByPetIdOrderByOccurredOnAsc(PET_ID)).thenReturn(List.of());

        PetArchiveView view = query.findByPetId(PET_ID).orElseThrow();

        assertTrue(view.hasNoRecords());
        assertEquals("咪咪", view.name());
    }

    @Test
    @DisplayName("查阅-03 有记录时按发生日期升序返回")
    void findByPetId_recordsSorted() {
        Pet pet = new Pet(1L, "旺财", "狗", null, null, null, null);
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(pet));
        when(healthRecordRepository.findByPetIdOrderByOccurredOnAsc(PET_ID)).thenReturn(
                List.of(
                        new HealthRecord(PET_ID, "就诊", LocalDate.of(2023, 2, 1), "感冒"),
                        new HealthRecord(PET_ID, "体重", LocalDate.of(2024, 8, 1), "13kg")));

        PetArchiveView view = query.findByPetId(PET_ID).orElseThrow();

        assertEquals(2, view.records().size());
        assertEquals(LocalDate.of(2023, 2, 1), view.records().get(0).occurredOn());
        assertEquals("体重", view.records().get(1).type());
    }

    @Test
    @DisplayName("查阅-04 档案编号没有对应宠物时返回空 Optional，不抛异常")
    void findByPetId_notFound() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.empty());

        Optional<PetArchiveView> result = assertDoesNotThrow(() -> query.findByPetId(PET_ID));

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("查阅-05 petId为空时返回空 Optional")
    void findByPetId_nullId() {
        assertTrue(query.findByPetId(null).isEmpty());
        verify(petRepository, never()).findById(any());
    }

    @Test
    @DisplayName("查阅-06 全程只读：不调用任何 save 或 delete")
    void findByPetId_readOnly() {
        Pet pet = new Pet(1L, "旺财", "狗", null, null, null, null);
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(pet));
        when(healthRecordRepository.findByPetIdOrderByOccurredOnAsc(PET_ID)).thenReturn(List.of());

        query.findByPetId(PET_ID);

        verify(petRepository, never()).save(any());
        verify(petRepository, never()).delete(any());
        verify(healthRecordRepository, never()).save(any());
        verify(healthRecordRepository, never()).delete(any());
    }
}
