package com.smartpet.service;

import com.smartpet.domain.HealthRecord;
import com.smartpet.domain.Pet;
import com.smartpet.repository.HealthRecordRepository;
import com.smartpet.repository.PetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 档案控制单元测试：不依赖 Navicat 或已启动的数据库，用 Mockito 模拟 Repository。
 * 覆盖 UC03/UC04/UC05 的基本成功场景和文档写明的全部拒绝条件。
 */
@ExtendWith(MockitoExtension.class)
class PetArchiveServiceTest {

    private static final Long OWNER = 1L;
    private static final Long OTHER_OWNER = 2L;
    private static final Long PET_ID = 10L;

    @Mock PetRepository petRepository;
    @Mock HealthRecordRepository healthRecordRepository;

    PetArchiveService service;

    @BeforeEach
    void setUp() {
        service = new PetArchiveService(petRepository, healthRecordRepository);
    }

    private Pet ownedPet() {
        return new Pet(OWNER, "旺财", "狗", "柯基", "公",
                LocalDate.of(2022, 5, 1), "活泼");
    }

    // ---------- UC03 新建宠物档案 ----------

    @Test
    @DisplayName("UC03-01 名称合法时保存档案并归入当前主人")
    void createArchive_success() {
        Pet saved = ownedPet();
        when(petRepository.save(any(Pet.class))).thenReturn(saved);

        service.createArchive(OWNER, "旺财", "狗", "柯基", "公",
                LocalDate.of(2022, 5, 1), "活泼");

        ArgumentCaptor<Pet> captor = ArgumentCaptor.forClass(Pet.class);
        verify(petRepository).save(captor.capture());
        assertEquals(OWNER, captor.getValue().getOwnerId());
        assertEquals("旺财", captor.getValue().getName());
    }

    @Test
    @DisplayName("UC03-02 名称为空(null)时不保存")
    void createArchive_nullName() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createArchive(OWNER, null, "狗", null, null, null, null));
        verify(petRepository, never()).save(any());
    }

    @Test
    @DisplayName("UC03-03 名称为空白字符串时不保存")
    void createArchive_blankName() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createArchive(OWNER, "   ", "狗", null, null, null, null));
        verify(petRepository, never()).save(any());
    }

    @Test
    @DisplayName("UC03-04 没有登录身份(ownerId为空)时不保存")
    void createArchive_noOwner() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createArchive(null, "旺财", "狗", null, null, null, null));
        verify(petRepository, never()).save(any());
    }

    // ---------- UC04 查看宠物档案 ----------

    @Test
    @DisplayName("UC04-01 按当前主人编号列出档案（只查自己的）")
    void listMyArchives_success() {
        when(petRepository.findByOwnerIdOrderByIdAsc(OWNER)).thenReturn(List.of(ownedPet()));

        List<Pet> result = service.listMyArchives(OWNER);

        assertEquals(1, result.size());
        assertEquals("旺财", result.get(0).getName());
        verify(petRepository).findByOwnerIdOrderByIdAsc(OWNER);
    }

    @Test
    @DisplayName("UC04-02 未登录时列表为空")
    void listMyArchives_noOwner() {
        assertTrue(service.listMyArchives(null).isEmpty());
        verify(petRepository, never()).findByOwnerIdOrderByIdAsc(any());
    }

    @Test
    @DisplayName("UC04-03 查看自己的档案：返回资料并按日期升序列出记录")
    void getMyArchive_owner_success() {
        Pet pet = ownedPet();
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(pet));
        when(healthRecordRepository.findByPetIdOrderByOccurredOnAsc(PET_ID)).thenReturn(
                List.of(
                        new HealthRecord(PET_ID, "疫苗接种", LocalDate.of(2023, 1, 10), "狂犬疫苗"),
                        new HealthRecord(PET_ID, "体重", LocalDate.of(2024, 3, 2), "12.5kg")));

        PetArchiveView view = service.getMyArchive(OWNER, PET_ID).orElseThrow();

        assertEquals("旺财", view.name());
        assertEquals(2, view.records().size());
        assertEquals("疫苗接种", view.records().get(0).type());
        assertEquals(LocalDate.of(2024, 3, 2), view.records().get(1).occurredOn());
    }

    @Test
    @DisplayName("UC04-04 没有健康记录时仍返回档案，记录列表为空")
    void getMyArchive_noRecords() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(ownedPet()));
        when(healthRecordRepository.findByPetIdOrderByOccurredOnAsc(PET_ID)).thenReturn(List.of());

        PetArchiveView view = service.getMyArchive(OWNER, PET_ID).orElseThrow();

        assertTrue(view.hasNoRecords());
        assertEquals("旺财", view.name());
    }

    @Test
    @DisplayName("UC04-05 查看不属于自己的档案：不返回、不展示")
    void getMyArchive_notOwner() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(ownedPet()));

        assertTrue(service.getMyArchive(OTHER_OWNER, PET_ID).isEmpty());
        verify(healthRecordRepository, never()).findByPetIdOrderByOccurredOnAsc(any());
    }

    @Test
    @DisplayName("UC04-06 档案编号不存在：不返回")
    void getMyArchive_notFound() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.empty());

        assertTrue(service.getMyArchive(OWNER, PET_ID).isEmpty());
    }

    // ---------- UC05 登记健康记录 ----------

    @Test
    @DisplayName("UC05-01 档案属于该主人且四类字段合法时新增记录，旧记录保留")
    void addHealthRecord_success() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(ownedPet()));
        HealthRecord saved = new HealthRecord(PET_ID, "驱虫", LocalDate.of(2024, 6, 1), "体内驱虫");
        when(healthRecordRepository.save(any(HealthRecord.class))).thenReturn(saved);

        Long id = service.addHealthRecord(OWNER, PET_ID, "驱虫",
                LocalDate.of(2024, 6, 1), "体内驱虫");

        assertNotNull(id);
        ArgumentCaptor<HealthRecord> captor = ArgumentCaptor.forClass(HealthRecord.class);
        verify(healthRecordRepository).save(captor.capture());
        assertEquals(PET_ID, captor.getValue().getPetId());
        assertEquals("驱虫", captor.getValue().getType());
        // 只调用一次 save，没有删除或覆盖旧记录
        verify(healthRecordRepository, never()).delete(any());
        verify(healthRecordRepository, times(1)).save(any());
    }

    @Test
    @DisplayName("UC05-02 未选定档案(petId为空)时不保存")
    void addHealthRecord_noPetId() {
        assertThrows(IllegalArgumentException.class,
                () -> service.addHealthRecord(OWNER, null, "驱虫", LocalDate.now(), "内容"));
        verify(healthRecordRepository, never()).save(any());
    }

    @Test
    @DisplayName("UC05-03 档案编号查不到时不保存")
    void addHealthRecord_petNotFound() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> service.addHealthRecord(OWNER, PET_ID, "驱虫", LocalDate.now(), "内容"));
        verify(healthRecordRepository, never()).save(any());
    }

    @Test
    @DisplayName("UC05-04 档案不属于该主人时不保存")
    void addHealthRecord_notOwner() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(ownedPet()));

        assertThrows(IllegalArgumentException.class,
                () -> service.addHealthRecord(OTHER_OWNER, PET_ID, "驱虫", LocalDate.now(), "内容"));
        verify(healthRecordRepository, never()).save(any());
    }

    @Test
    @DisplayName("UC05-05 类型不是四类之一时不保存")
    void addHealthRecord_invalidType() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(ownedPet()));

        assertThrows(IllegalArgumentException.class,
                () -> service.addHealthRecord(OWNER, PET_ID, "洗澡", LocalDate.now(), "内容"));
        verify(healthRecordRepository, never()).save(any());
    }

    @Test
    @DisplayName("UC05-06 发生日期为空时不保存")
    void addHealthRecord_nullDate() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(ownedPet()));

        assertThrows(IllegalArgumentException.class,
                () -> service.addHealthRecord(OWNER, PET_ID, "驱虫", null, "内容"));
        verify(healthRecordRepository, never()).save(any());
    }

    @Test
    @DisplayName("UC05-07 内容为空时不保存")
    void addHealthRecord_blankContent() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(ownedPet()));

        assertThrows(IllegalArgumentException.class,
                () -> service.addHealthRecord(OWNER, PET_ID, "驱虫", LocalDate.now(), "  "));
        verify(healthRecordRepository, never()).save(any());
    }

    // ---------- 四类合法类型逐一验证 ----------

    @Test
    @DisplayName("UC05-08 疫苗接种、驱虫、就诊、体重四类均可保存")
    void addHealthRecord_allFourTypes() {
        when(petRepository.findById(PET_ID)).thenReturn(Optional.of(ownedPet()));
        when(healthRecordRepository.save(any(HealthRecord.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        for (String type : PetArchiveService.RECORD_TYPES) {
            assertDoesNotThrow(() -> service.addHealthRecord(
                    OWNER, PET_ID, type, LocalDate.now(), "测试" + type));
        }
        verify(healthRecordRepository, times(4)).save(any());
    }
}
