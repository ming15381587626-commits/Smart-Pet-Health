package com.smartpet.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartpet.domain.HealthRecord;
import com.smartpet.domain.Pet;
import com.smartpet.domain.RecordType;
import com.smartpet.domain.Species;
import com.smartpet.repository.HealthRecordRepository;
import com.smartpet.repository.PetRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 档案控制单元测试：不依赖 Navicat 或已启动的数据库，用 Mockito 模拟 Repository。
 * 覆盖 UC03/UC04/UC05 基本成功场景和文档写明的拒绝保存条件。
 */
@ExtendWith(MockitoExtension.class)
class PetArchiveServiceTest {

    private static final Long OWNER = 1L;
    private static final Long OTHER_OWNER = 2L;
    private static final Long PET_ID = 10L;

    @Mock
    private PetRepository petRepository;
    @Mock
    private HealthRecordRepository healthRecordRepository;

    private PetArchiveService service;

    @BeforeEach
    void setUp() {
        service = new PetArchiveService(petRepository, healthRecordRepository);
    }

    private Pet ownedPet() {
        Pet pet = new Pet(OWNER, "旺财", Species.DOG, "柯基", "公",
                LocalDate.of(2022, 5, 1), "活泼");
        // 真实持久化后才有 id；这里用反射注入，避免 toView 以 null id 查询记录
        ReflectionTestUtils.setField(pet, "id", PET_ID);
        return pet;
    }

    // ---------- UC03 ----------

    @Test
    void createArchive_success() {
        when(petRepository.save(any(Pet.class))).thenReturn(ownedPet());

        service.createArchive(OWNER, "旺财", Species.DOG, "柯基", "公",
                LocalDate.of(2022, 5, 1), "活泼");

        ArgumentCaptor<Pet> captor = ArgumentCaptor.forClass(Pet.class);
        verify(petRepository).save(captor.capture());
        assertEquals(OWNER, captor.getValue().getOwnerId());
        assertEquals("旺财", captor.getValue().getName());
        assertEquals(Species.DOG, captor.getValue().getSpecies());
    }

    @Test
    void createArchive_nullName() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createArchive(OWNER, null, Species.DOG, null, null, null, null));
        verify(petRepository, never()).save(any());
    }

    @Test
    void createArchive_blankName() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createArchive(OWNER, "   ", Species.DOG, null, null, null, null));
        verify(petRepository, never()).save(any());
    }

    @Test
    void createArchive_noOwner() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createArchive(null, "旺财", Species.DOG, null, null, null, null));
        verify(petRepository, never()).save(any());
    }

    // ---------- UC04 ----------

    @Test
    void listMyArchives_success() {
        when(petRepository.findByOwnerIdOrderByIdAsc(OWNER)).thenReturn(List.of(ownedPet()));

        List<Pet> result = service.listMyArchives(OWNER);

        assertEquals(1, result.size());
        assertEquals("旺财", result.get(0).getName());
        verify(petRepository).findByOwnerIdOrderByIdAsc(OWNER);
    }

    @Test
    void listMyArchives_noOwner() {
        assertTrue(service.listMyArchives(null).isEmpty());
        verify(petRepository, never()).findByOwnerIdOrderByIdAsc(any());
    }

    @Test
    void getMyArchive_owner_success() {
        Pet pet = ownedPet();
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(pet));
        when(healthRecordRepository.findByPetIdOrderByOccurredOnAsc(PET_ID)).thenReturn(List.of(
                new HealthRecord(PET_ID, RecordType.VACCINE, LocalDate.of(2023, 1, 10), "狂犬疫苗"),
                new HealthRecord(PET_ID, RecordType.WEIGHT, LocalDate.of(2024, 3, 2), "12.5kg")));

        PetArchiveView view = service.getMyArchive(OWNER, PET_ID).orElseThrow();

        assertEquals("旺财", view.name());
        assertEquals("狗", view.species());
        assertEquals(2, view.records().size());
        assertEquals("疫苗接种", view.records().get(0).type());
        assertEquals(LocalDate.of(2024, 3, 2), view.records().get(1).occurredOn());
    }

    @Test
    void getMyArchive_noRecords() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(ownedPet()));
        when(healthRecordRepository.findByPetIdOrderByOccurredOnAsc(PET_ID)).thenReturn(List.of());

        PetArchiveView view = service.getMyArchive(OWNER, PET_ID).orElseThrow();

        assertTrue(view.records().isEmpty());
        assertEquals("旺财", view.name());
    }

    @Test
    void getMyArchive_notOwner() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(ownedPet()));

        assertTrue(service.getMyArchive(OTHER_OWNER, PET_ID).isEmpty());
        verify(healthRecordRepository, never()).findByPetIdOrderByOccurredOnAsc(any());
    }

    @Test
    void getMyArchive_notFound() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.empty());

        assertTrue(service.getMyArchive(OWNER, PET_ID).isEmpty());
    }

    // ---------- UC05 ----------

    @Test
    void addHealthRecord_success() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(ownedPet()));
        HealthRecord saved = new HealthRecord(PET_ID, RecordType.DEWORM,
                LocalDate.of(2024, 6, 1), "体内驱虫");
        ReflectionTestUtils.setField(saved, "id", 99L); // 模拟数据库生成主键
        when(healthRecordRepository.save(any(HealthRecord.class))).thenReturn(saved);

        Long id = service.addHealthRecord(OWNER, PET_ID, RecordType.DEWORM,
                LocalDate.of(2024, 6, 1), "体内驱虫");

        assertNotNull(id);
        ArgumentCaptor<HealthRecord> captor = ArgumentCaptor.forClass(HealthRecord.class);
        verify(healthRecordRepository).save(captor.capture());
        assertEquals(PET_ID, captor.getValue().getPetId());
        assertEquals(RecordType.DEWORM, captor.getValue().getType());
        verify(healthRecordRepository, never()).delete(any()); // 旧记录保留
        verify(healthRecordRepository, times(1)).save(any());
    }

    @Test
    void addHealthRecord_noPetId() {
        assertThrows(IllegalArgumentException.class,
                () -> service.addHealthRecord(OWNER, null, RecordType.DEWORM, LocalDate.now(), "内容"));
        verify(healthRecordRepository, never()).save(any());
    }

    @Test
    void addHealthRecord_petNotFound() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> service.addHealthRecord(OWNER, PET_ID, RecordType.DEWORM, LocalDate.now(), "内容"));
        verify(healthRecordRepository, never()).save(any());
    }

    @Test
    void addHealthRecord_notOwner() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(ownedPet()));

        assertThrows(IllegalArgumentException.class,
                () -> service.addHealthRecord(OTHER_OWNER, PET_ID, RecordType.DEWORM, LocalDate.now(), "内容"));
        verify(healthRecordRepository, never()).save(any());
    }

    @Test
    void addHealthRecord_nullType() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(ownedPet()));

        assertThrows(IllegalArgumentException.class,
                () -> service.addHealthRecord(OWNER, PET_ID, null, LocalDate.now(), "内容"));
        verify(healthRecordRepository, never()).save(any());
    }

    @Test
    void addHealthRecord_nullDate() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(ownedPet()));

        assertThrows(IllegalArgumentException.class,
                () -> service.addHealthRecord(OWNER, PET_ID, RecordType.DEWORM, null, "内容"));
        verify(healthRecordRepository, never()).save(any());
    }

    @Test
    void addHealthRecord_blankContent() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(ownedPet()));

        assertThrows(IllegalArgumentException.class,
                () -> service.addHealthRecord(OWNER, PET_ID, RecordType.DEWORM, LocalDate.now(), "  "));
        verify(healthRecordRepository, never()).save(any());
    }

    @Test
    void addHealthRecord_allFourTypes() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(ownedPet()));
        when(healthRecordRepository.save(any(HealthRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        for (RecordType type : RecordType.values()) {
            assertDoesNotThrow(() -> service.addHealthRecord(
                    OWNER, PET_ID, type, LocalDate.now(), "测试" + type.label()));
        }
        verify(healthRecordRepository, times(4)).save(any());
    }
}
