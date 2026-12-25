package net.hwyz.iov.cloud.mkt.crm.service.it;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.baomidou.mybatisplus.autoconfigure.MybatisPlusLanguageDriverAutoConfiguration;
import net.hwyz.iov.cloud.edd.mdm.api.vo.response.CarLineResponse;
import net.hwyz.iov.cloud.edd.org.api.vo.DealershipExService;
import net.hwyz.iov.cloud.edd.vmd.api.vo.response.VehicleExResponse;
import net.hwyz.iov.cloud.framework.mysql.config.MyBatisMetaObjectHandler;
import net.hwyz.iov.cloud.framework.mysql.config.MyBatisPlusConfig;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveActionCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveCreateCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveRescheduleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveSlotCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveVehicleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmPageView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveAppointmentView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmMobileTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveVehicleView;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveAdminAppService;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveAppService;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveMetaAppService;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveReminderAppService;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.CrmNotificationType;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveAppointmentStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmNotificationGateway;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.external.CrmMdmCarLineClient;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.external.CrmOrgDealershipClient;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.external.CrmVmdVehicleClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.JdbcTemplateAutoConfiguration;
import org.springframework.boot.autoconfigure.transaction.TransactionAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import net.hwyz.iov.cloud.edd.umr.api.service.MessageService;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmNotificationMessage;

/**
 * 预约试驾全链路真实 MySQL 集成测试（MKT-CRM-DSN-CR-001）。
 * <p>
 * 执行方式（需要本地或 CI MySQL）：
 * <pre>
 * mvn test -Dit.mysql.password=&lt;password&gt; [-Dit.mysql.username=root] \
 *          [-Dit.mysql.host=127.0.0.1] [-Dit.mysql.port=3306] [-Dit.mysql.db=db_crm_it]
 * </pre>
 * 未提供密码时显式跳过（不伪造通过）。
 *
 * @author hwyz_leo
 */
@EnabledIfSystemProperty(named = "it.mysql.password", matches = ".+")
@SpringBootTest(classes = CrmFlowIT.TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.cloud.nacos.config.enabled=false",
                "spring.cloud.nacos.discovery.enabled=false",
                "spring.datasource.url=jdbc:mysql://${it.mysql.host:127.0.0.1}:${it.mysql.port:3306}/${it.mysql.db:db_crm_it}"
                        + "?useUnicode=true&characterEncoding=utf8&allowMultiQueries=true"
                        + "&allowPublicKeyRetrieval=true&useSSL=false&connectionTimeZone=UTC"
                        + "&forceConnectionTimeZoneToSession=true&preserveInstants=true&createDatabaseIfNotExist=true",
                "spring.datasource.username=${it.mysql.username:root}",
                "spring.datasource.password=${it.mysql.password:}",
                "spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
                "spring.flyway.enabled=true",
                "spring.flyway.locations=classpath:db/migration",
                "spring.flyway.baseline-on-migrate=true",
                "spring.flyway.baseline-version=0",
                "spring.flyway.validate-on-migrate=true",
                "iov.web.jackson.zone-id=UTC",
                "iov.mysql.mapper-validation.mode=fail",
                "mybatis-plus.mapper-locations=classpath*:mappers/*.xml",
                "crm.reminder.enabled=false",
                "crm.reminder.lead-minutes=2880"
        })
class CrmFlowIT {

    private static final String OPERATOR = "tester";
    private static final String DEALER = "D_IT";
    private static final String SERIES = "CL_IT";
    private static final String DEALER_2 = "D_IT2";
    private static final String SERIES_2 = "CL_IT2";

    @Autowired
    private CrmTestDriveAppService appService;
    @Autowired
    private CrmTestDriveAdminAppService adminAppService;
    @Autowired
    private CrmTestDriveMetaAppService metaAppService;
    @Autowired
    private CrmTestDriveReminderAppService reminderAppService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private CrmMdmCarLineClient carLineClient;
    @MockBean
    private CrmOrgDealershipClient dealershipClient;
    @MockBean
    private CrmVmdVehicleClient vehicleClient;
    @MockBean
    private CrmNotificationGateway notificationGateway;
    @MockBean
    private MessageService messageService;

    @BeforeEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM crm_test_drive_appointment");
        jdbcTemplate.update("DELETE FROM crm_test_drive_vehicle");
        jdbcTemplate.update("DELETE FROM crm_test_drive_slot");
        lenient().when(carLineClient.getByCode(SERIES)).thenReturn(CarLineResponse.builder()
                .code(SERIES).name("IT车型").nameLocal("IT车系").build());
        lenient().when(dealershipClient.getByCode(DEALER)).thenReturn(DealershipExService.builder()
                .code(DEALER).name("IT门店").address("IT地址").build());
        lenient().when(carLineClient.getByCode(SERIES_2)).thenReturn(CarLineResponse.builder()
                .code(SERIES_2).name("IT车型2").nameLocal("IT车系2").build());
        lenient().when(dealershipClient.getByCode(DEALER_2)).thenReturn(DealershipExService.builder()
                .code(DEALER_2).name("IT门店2").address("IT地址2").build());
        lenient().when(vehicleClient.getByVin("VIN_IT")).thenReturn(VehicleExResponse.builder()
                .vin("VIN_IT").build());
    }

    @Test
    @DisplayName("AT-001：配置资源/配额 → 手机端预约 → 查询详情 → 后台确认/完成")
    void 全流程闭环() {
        LocalDate date = LocalDate.now(ZoneOffset.UTC).plusDays(10);
        CrmTestDriveVehicleView vehicle = adminAppService.createVehicle(CrmTestDriveVehicleCmd.builder()
                .operator(OPERATOR).dealershipCode(DEALER).seriesCode(SERIES).vin("VIN_IT").build());
        assertNotNull(vehicle.getId());
        adminAppService.createSlot(slotCmd(DEALER, date, "AM", LocalTime.of(9, 0), LocalTime.of(10, 0), 2));

        List<CrmMobileTestDriveSlotView> slots = metaAppService.listSlots(DEALER, date);
        assertEquals(1, slots.size());
        assertEquals(2, slots.get(0).getRemainingCount());

        CrmTestDriveAppointmentView created = appService.create(createCmd("u1", date, "AM").build());
        assertEquals(TestDriveAppointmentStatus.PENDING_CONFIRM.name(), created.getStatus());
        assertNotNull(created.getAppointmentNo());
        assertEquals(1, count("SELECT booked_count FROM crm_test_drive_slot WHERE dealership_code = ?"
                + " AND test_drive_date = ? AND slot_code = ?", DEALER, date, "AM"));
        verify(notificationGateway).send(argThat((CrmNotificationMessage m) ->
                m.getType() == CrmNotificationType.APPOINTMENT_SUBMITTED
                        && "u1".equals(m.getUserId()) && "13800000001".equals(m.getPhone())));

        CrmPageView<CrmTestDriveAppointmentView> mine = appService.listMine("u1", 0, 10);
        assertEquals(1L, mine.getTotal());
        assertEquals(created.getAppointmentNo(), mine.getItems().get(0).getAppointmentNo());
        assertEquals(0L, appService.listMine("u2", 0, 10).getTotal());

        CrmTestDriveAppointmentView confirmed = adminAppService.confirm(CrmTestDriveActionCmd.builder()
                .operator(OPERATOR).appointmentNo(created.getAppointmentNo()).salesStaffId("staff_1").build());
        assertEquals(TestDriveAppointmentStatus.CONFIRMED.name(), confirmed.getStatus());
        assertEquals("staff_1", confirmed.getSalesStaffId());
        verify(notificationGateway).send(argThat((CrmNotificationMessage m) ->
                m.getType() == CrmNotificationType.APPOINTMENT_CONFIRMED
                        && "u1".equals(m.getUserId()) && "13800000001".equals(m.getPhone())));

        CrmTestDriveAppointmentView completed = adminAppService.complete(CrmTestDriveActionCmd.builder()
                .operator(OPERATOR).appointmentNo(created.getAppointmentNo()).build());
        assertEquals(TestDriveAppointmentStatus.COMPLETED.name(), completed.getStatus());
        assertEquals(1, count("SELECT booked_count FROM crm_test_drive_slot WHERE dealership_code = ?"
                + " AND test_drive_date = ? AND slot_code = ?", DEALER, date, "AM"));
    }

    @Test
    @DisplayName("AT-002：配额并发扣减不超卖（quota=1 两个用户并发仅一人成功，另一人 103004）")
    void 并发配额扣减() throws Exception {
        LocalDate date = LocalDate.now(ZoneOffset.UTC).plusDays(11);
        adminAppService.createVehicle(CrmTestDriveVehicleCmd.builder()
                .operator(OPERATOR).dealershipCode(DEALER).seriesCode(SERIES).build());
        adminAppService.createSlot(slotCmd(DEALER, date, "AM", LocalTime.of(9, 0), LocalTime.of(10, 0), 1));
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<String> f1 = pool.submit(() -> createConcurrently("u1", date, ready, start));
            Future<String> f2 = pool.submit(() -> createConcurrently("u2", date, ready, start));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            String r1 = f1.get(10, TimeUnit.SECONDS);
            String r2 = f2.get(10, TimeUnit.SECONDS);
            int ok = 0;
            int full = 0;
            for (String r : List.of(r1, r2)) {
                if ("OK".equals(r)) {
                    ok++;
                } else if (CrmErrorCode.CRM_SLOT_FULL.getCode().equals(r)) {
                    full++;
                }
            }
            assertEquals(1, ok, "并发预约只能成功一个");
            assertEquals(1, full, "另一并发预约应返回时段已约满");
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1L, count("SELECT booked_count FROM crm_test_drive_slot WHERE dealership_code = ?"
                + " AND test_drive_date = ? AND slot_code = ?", DEALER, date, "AM"));
        assertEquals(1L, count("SELECT COUNT(*) FROM crm_test_drive_appointment"));
    }

    @Test
    @DisplayName("AT-003：重复预约返回已存在单号；取消释放配额后可重新预约")
    void 重复预约与取消释放() {
        LocalDate date = LocalDate.now(ZoneOffset.UTC).plusDays(12);
        adminAppService.createVehicle(CrmTestDriveVehicleCmd.builder()
                .operator(OPERATOR).dealershipCode(DEALER).seriesCode(SERIES).build());
        adminAppService.createSlot(slotCmd(DEALER, date, "AM", LocalTime.of(9, 0), LocalTime.of(10, 0), 2));
        CrmTestDriveAppointmentView created = appService.create(createCmd("u1", date, "AM").build());

        CrmException duplicate = assertThrows(CrmException.class,
                () -> appService.create(createCmd("u1", date, "AM").build()));
        assertEquals(CrmErrorCode.CRM_DUPLICATE_APPOINTMENT.getCode(), duplicate.getErrorCode().getCode());
        assertTrue(duplicate.getMessage().contains(created.getAppointmentNo()));

        CrmTestDriveAppointmentView cancelled = appService.cancel("u1", created.getAppointmentNo(), "行程冲突");
        assertEquals(TestDriveAppointmentStatus.CANCELLED.name(), cancelled.getStatus());
        assertEquals(0L, count("SELECT booked_count FROM crm_test_drive_slot WHERE dealership_code = ?"
                + " AND test_drive_date = ? AND slot_code = ?", DEALER, date, "AM"));

        // 非本人访问他人预约单
        CrmException forbidden = assertThrows(CrmException.class,
                () -> appService.detail("u2", created.getAppointmentNo()));
        assertEquals(CrmErrorCode.CRM_NO_PERMISSION.getCode(), forbidden.getErrorCode().getCode());

        // 取消后可重新预约同一时段
        CrmTestDriveAppointmentView again = appService.create(createCmd("u1", date, "AM").build());
        assertEquals(TestDriveAppointmentStatus.PENDING_CONFIRM.name(), again.getStatus());
    }

    @Test
    @DisplayName("AT-004：改期取消原单释放配额 + 新单关联原单号")
    void 改期() {
        LocalDate date = LocalDate.now(ZoneOffset.UTC).plusDays(13);
        LocalDate newDate = LocalDate.now(ZoneOffset.UTC).plusDays(14);
        adminAppService.createVehicle(CrmTestDriveVehicleCmd.builder()
                .operator(OPERATOR).dealershipCode(DEALER).seriesCode(SERIES).build());
        adminAppService.createSlot(slotCmd(DEALER, date, "AM", LocalTime.of(9, 0), LocalTime.of(10, 0), 2));
        adminAppService.createSlot(slotCmd(DEALER, newDate, "PM", LocalTime.of(14, 0), LocalTime.of(15, 0), 2));
        CrmTestDriveAppointmentView created = appService.create(createCmd("u1", date, "AM").build());

        CrmTestDriveAppointmentView rescheduled = appService.reschedule(CrmTestDriveRescheduleCmd.builder()
                .userId("u1").appointmentNo(created.getAppointmentNo())
                .testDriveDate(newDate).slotCode("PM").remark("改期").build());
        assertEquals(TestDriveAppointmentStatus.PENDING_CONFIRM.name(), rescheduled.getStatus());
        assertEquals(created.getAppointmentNo(), rescheduled.getOriginAppointmentNo());
        assertEquals(newDate, rescheduled.getTestDriveDate());
        assertEquals(TestDriveAppointmentStatus.CANCELLED.name(),
                appService.detail("u1", created.getAppointmentNo()).getStatus());
        assertEquals(0L, count("SELECT booked_count FROM crm_test_drive_slot WHERE dealership_code = ?"
                + " AND test_drive_date = ? AND slot_code = ?", DEALER, date, "AM"));
        assertEquals(1L, count("SELECT booked_count FROM crm_test_drive_slot WHERE dealership_code = ?"
                + " AND test_drive_date = ? AND slot_code = ?", DEALER, newDate, "PM"));

        // 改期可更换门店/车系：按目标门店车系校验资源与配额，原单释放
        adminAppService.createVehicle(CrmTestDriveVehicleCmd.builder()
                .operator(OPERATOR).dealershipCode(DEALER_2).seriesCode(SERIES_2).build());
        LocalDate date3 = LocalDate.now(ZoneOffset.UTC).plusDays(18);
        adminAppService.createSlot(slotCmd(DEALER_2, date3, "AM", LocalTime.of(9, 0), LocalTime.of(10, 0), 2));
        CrmTestDriveAppointmentView moved = appService.reschedule(CrmTestDriveRescheduleCmd.builder()
                .userId("u1").appointmentNo(rescheduled.getAppointmentNo())
                .testDriveDate(date3).slotCode("AM")
                .dealershipCode(DEALER_2).seriesCode(SERIES_2).remark("换店换车型").build());
        assertEquals(DEALER_2, moved.getDealershipCode());
        assertEquals(SERIES_2, moved.getSeriesCode());
        assertEquals(rescheduled.getAppointmentNo(), moved.getOriginAppointmentNo());
        assertEquals(TestDriveAppointmentStatus.CANCELLED.name(),
                appService.detail("u1", rescheduled.getAppointmentNo()).getStatus());
        assertEquals(0L, count("SELECT booked_count FROM crm_test_drive_slot WHERE dealership_code = ?"
                + " AND test_drive_date = ? AND slot_code = ?", DEALER, newDate, "PM"));
        assertEquals(1L, count("SELECT booked_count FROM crm_test_drive_slot WHERE dealership_code = ?"
                + " AND test_drive_date = ? AND slot_code = ?", DEALER_2, date3, "AM"));

        // 后台非法流转：待确认直接完成 -> 103009
        CrmException illegal = assertThrows(CrmException.class,
                () -> adminAppService.complete(CrmTestDriveActionCmd.builder()
                        .operator(OPERATOR).appointmentNo(moved.getAppointmentNo()).build()));
        assertEquals(CrmErrorCode.CRM_STATE_CONFLICT.getCode(), illegal.getErrorCode().getCode());
    }

    @Test
    @DisplayName("AT-005：试驾车资源下线拒绝新增预约，存量预约可取消；后台取消释放配额")
    void 资源下线与后台取消() {
        LocalDate date = LocalDate.now(ZoneOffset.UTC).plusDays(15);
        CrmTestDriveVehicleView vehicle = adminAppService.createVehicle(CrmTestDriveVehicleCmd.builder()
                .operator(OPERATOR).dealershipCode(DEALER).seriesCode(SERIES).build());
        adminAppService.createSlot(slotCmd(DEALER, date, "AM", LocalTime.of(9, 0), LocalTime.of(10, 0), 2));
        CrmTestDriveAppointmentView existing = appService.create(createCmd("u1", date, "AM").build());

        adminAppService.updateVehicle(CrmTestDriveVehicleCmd.builder()
                .id(vehicle.getId()).operator(OPERATOR).dealershipCode(DEALER).seriesCode(SERIES)
                .status("OFFLINE").build());

        CrmException unavailable = assertThrows(CrmException.class,
                () -> appService.create(createCmd("u2", date, "AM").build()));
        assertEquals(CrmErrorCode.CRM_TEST_DRIVE_VEHICLE_UNAVAILABLE.getCode(),
                unavailable.getErrorCode().getCode());

        // 存量预约仍可后台取消并释放配额
        CrmTestDriveAppointmentView cancelled = adminAppService.cancel(CrmTestDriveActionCmd.builder()
                .operator(OPERATOR).appointmentNo(existing.getAppointmentNo()).cancelReason("门店闭店").build());
        assertEquals(TestDriveAppointmentStatus.CANCELLED.name(), cancelled.getStatus());
        assertEquals(0L, count("SELECT booked_count FROM crm_test_drive_slot WHERE dealership_code = ?"
                + " AND test_drive_date = ? AND slot_code = ?", DEALER, date, "AM"));
    }

    @Test
    @DisplayName("AT-006：时段配额约束（重复配置/低于已预约/有预约改编码/有预约删除）+ 乐观锁")
    void 时段配额约束() {
        LocalDate date = LocalDate.now(ZoneOffset.UTC).plusDays(16);
        adminAppService.createVehicle(CrmTestDriveVehicleCmd.builder()
                .operator(OPERATOR).dealershipCode(DEALER).seriesCode(SERIES).build());
        CrmTestDriveSlotView slot = adminAppService.createSlot(
                slotCmd(DEALER, date, "AM", LocalTime.of(9, 0), LocalTime.of(10, 0), 2));

        CrmException duplicate = assertThrows(CrmException.class, () -> adminAppService.createSlot(
                slotCmd(DEALER, date, "AM", LocalTime.of(9, 0), LocalTime.of(10, 0), 2)));
        assertEquals(CrmErrorCode.CRM_SLOT_CONFLICT.getCode(), duplicate.getErrorCode().getCode());

        appService.create(createCmd("u1", date, "AM").build());

        CrmException belowBooked = assertThrows(CrmException.class, () -> adminAppService.updateSlot(
                CrmTestDriveSlotCmd.builder().id(slot.getId()).operator(OPERATOR)
                        .dealershipCode(DEALER).testDriveDate(date).slotCode("AM")
                        .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0)).quota(0).build()));
        assertEquals(CrmErrorCode.CRM_INVALID_ARGUMENT.getCode(), belowBooked.getErrorCode().getCode());

        CrmException keyChanged = assertThrows(CrmException.class, () -> adminAppService.updateSlot(
                CrmTestDriveSlotCmd.builder().id(slot.getId()).operator(OPERATOR)
                        .dealershipCode(DEALER).testDriveDate(date).slotCode("AM2")
                        .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0)).quota(3).build()));
        assertEquals(CrmErrorCode.CRM_STATE_CONFLICT.getCode(), keyChanged.getErrorCode().getCode());

        CrmException deleteBooked = assertThrows(CrmException.class,
                () -> adminAppService.deleteSlot(slot.getId()));
        assertEquals(CrmErrorCode.CRM_STATE_CONFLICT.getCode(), deleteBooked.getErrorCode().getCode());

        // 提高配额成功（乐观锁）
        CrmTestDriveSlotView updated = adminAppService.updateSlot(
                CrmTestDriveSlotCmd.builder().id(slot.getId()).operator(OPERATOR)
                        .dealershipCode(DEALER).testDriveDate(date).slotCode("AM")
                        .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0)).quota(5).build());
        assertEquals(5, updated.getQuota());
        assertEquals(4, updated.getRemainingCount());
        // 预约扣减 version 0→1，配置更新 version 1→2
        assertEquals(2L, count("SELECT version FROM crm_test_drive_slot WHERE id = ?", slot.getId()));
    }

    @Test
    @DisplayName("AT-007：试驾前提醒扫描 CAS 幂等 + 通知失败不阻塞预约")
    void 试驾前提醒与通知失败() {
        LocalDate tomorrow = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        adminAppService.createVehicle(CrmTestDriveVehicleCmd.builder()
                .operator(OPERATOR).dealershipCode(DEALER).seriesCode(SERIES).build());
        adminAppService.createSlot(slotCmd(DEALER, tomorrow, "PM", LocalTime.of(23, 0), LocalTime.of(23, 30), 2));
        CrmTestDriveAppointmentView created = appService.create(createCmd("u1", tomorrow, "PM").build());
        adminAppService.confirm(CrmTestDriveActionCmd.builder()
                .operator(OPERATOR).appointmentNo(created.getAppointmentNo()).build());

        int first = reminderAppService.sendDueReminders();
        int second = reminderAppService.sendDueReminders();
        assertEquals(1, first);
        assertEquals(0, second);
        assertEquals(1L, count("SELECT reminder_sent FROM crm_test_drive_appointment WHERE appointment_no = ?",
                created.getAppointmentNo()));
        verify(notificationGateway).send(argThat((CrmNotificationMessage m) ->
                m.getType() == CrmNotificationType.APPOINTMENT_REMINDER
                        && "u1".equals(m.getUserId()) && "13800000001".equals(m.getPhone())));

        // 通知失败不阻塞主流程
        org.mockito.Mockito.doThrow(new RuntimeException("sms down")).when(notificationGateway)
                .send(any());
        LocalDate date = LocalDate.now(ZoneOffset.UTC).plusDays(17);
        adminAppService.createSlot(slotCmd(DEALER, date, "AM", LocalTime.of(9, 0), LocalTime.of(10, 0), 2));
        CrmTestDriveAppointmentView stillCreated = appService.create(createCmd("u9", date, "AM").build());
        assertEquals(TestDriveAppointmentStatus.PENDING_CONFIRM.name(), stillCreated.getStatus());
    }

    private String createConcurrently(String userId, LocalDate date, CountDownLatch ready,
                                      CountDownLatch start) throws Exception {
        ready.countDown();
        start.await(5, TimeUnit.SECONDS);
        try {
            return appService.create(createCmd(userId, date, "AM").build()) != null ? "OK" : "UNKNOWN";
        } catch (CrmException exception) {
            return exception.getErrorCode().getCode();
        }
    }

    private CrmTestDriveCreateCmd.CrmTestDriveCreateCmdBuilder createCmd(String userId, LocalDate date, String slot) {
        return CrmTestDriveCreateCmd.builder()
                .userId(userId).userName("用户" + userId).phone("1380000000" + userId.substring(userId.length() - 1))
                .seriesCode(SERIES).dealershipCode(DEALER).testDriveDate(date).slotCode(slot)
                .remark("IT").hasLicense(true);
    }

    private CrmTestDriveSlotCmd slotCmd(String dealer, LocalDate date, String slot,
                                        LocalTime start, LocalTime end, int quota) {
        return CrmTestDriveSlotCmd.builder()
                .operator(OPERATOR).dealershipCode(dealer).testDriveDate(date).slotCode(slot)
                .startTime(start).endTime(end).quota(quota).build();
    }

    private long count(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }

    @SpringBootConfiguration
    @ImportAutoConfiguration({
            DataSourceAutoConfiguration.class,
            DataSourceTransactionManagerAutoConfiguration.class,
            JdbcTemplateAutoConfiguration.class,
            TransactionAutoConfiguration.class,
            MybatisPlusAutoConfiguration.class,
            MybatisPlusLanguageDriverAutoConfiguration.class,
            FlywayAutoConfiguration.class
    })
    @ComponentScan(basePackages = "net.hwyz.iov.cloud.mkt.crm.service",
            excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
                    classes = net.hwyz.iov.cloud.mkt.crm.service.CrmApplication.class))
    @Import({MyBatisPlusConfig.class, MyBatisMetaObjectHandler.class})
    @MapperScan("net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.mapper")
    static class TestApplication {
    }
}
