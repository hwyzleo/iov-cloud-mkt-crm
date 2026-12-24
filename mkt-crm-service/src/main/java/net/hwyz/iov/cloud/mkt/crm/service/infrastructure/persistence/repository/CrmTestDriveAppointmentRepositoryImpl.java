package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveAppointmentStatus;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmPage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointment;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointmentQuery;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveAppointmentRepository;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.converter.CrmConverter;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.mapper.CrmTestDriveAppointmentMapper;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.persistence.po.CrmTestDriveAppointmentPo;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 试驾预约单仓储实现（列表查询全部走 SQL 物理分页）。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CrmTestDriveAppointmentRepositoryImpl implements CrmTestDriveAppointmentRepository {

    private final CrmTestDriveAppointmentMapper appointmentMapper;

    @Override
    public void insert(CrmTestDriveAppointment appointment) {
        CrmTestDriveAppointmentPo po = CrmConverter.fromDomain(appointment);
        appointmentMapper.insert(po);
        appointment.setId(po.getId());
    }

    @Override
    public Optional<CrmTestDriveAppointment> findByAppointmentNo(String appointmentNo) {
        return Optional.ofNullable(appointmentMapper.selectOne(new QueryWrapper<CrmTestDriveAppointmentPo>()
                        .eq("appointment_no", appointmentNo)))
                .map(CrmConverter::toDomain);
    }

    @Override
    public Optional<CrmTestDriveAppointment> findActiveDuplicate(String userId, String dealershipCode,
                                                                 String seriesCode, LocalDate testDriveDate,
                                                                 String slotCode, String excludeAppointmentNo) {
        QueryWrapper<CrmTestDriveAppointmentPo> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .eq("dealership_code", dealershipCode)
                .eq("series_code", seriesCode)
                .eq("test_drive_date", testDriveDate)
                .eq("slot_code", slotCode)
                .in("status", TestDriveAppointmentStatus.PENDING_CONFIRM.name(),
                        TestDriveAppointmentStatus.CONFIRMED.name());
        if (StringUtils.hasText(excludeAppointmentNo)) {
            wrapper.ne("appointment_no", excludeAppointmentNo);
        }
        wrapper.last("LIMIT 1");
        List<CrmTestDriveAppointmentPo> list = appointmentMapper.selectList(wrapper);
        return list.isEmpty() ? Optional.empty() : Optional.of(CrmConverter.toDomain(list.get(0)));
    }

    @Override
    public CrmPage<CrmTestDriveAppointment> search(CrmTestDriveAppointmentQuery query) {
        QueryWrapper<CrmTestDriveAppointmentPo> wrapper = new QueryWrapper<>();
        if (StringUtils.hasText(query.getUserId())) {
            wrapper.eq("user_id", query.getUserId().trim());
        }
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus().name());
        }
        if (StringUtils.hasText(query.getDealershipCode())) {
            wrapper.eq("dealership_code", query.getDealershipCode().trim());
        }
        if (query.getTestDriveDate() != null) {
            wrapper.eq("test_drive_date", query.getTestDriveDate());
        }
        wrapper.orderByDesc("created_at").orderByDesc("id");
        Page<CrmTestDriveAppointmentPo> result = appointmentMapper.selectPage(
                new Page<>(query.getPage() + 1L, query.getSize()), wrapper);
        return CrmPage.<CrmTestDriveAppointment>builder()
                .items(result.getRecords().stream().map(CrmConverter::toDomain).collect(Collectors.toList()))
                .total(result.getTotal())
                .page(query.getPage())
                .size(query.getSize())
                .build();
    }

    @Override
    public int updateWithVersion(CrmTestDriveAppointment appointment, int expectedVersion) {
        UpdateWrapper<CrmTestDriveAppointmentPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("appointment_no", appointment.getAppointmentNo())
                .eq("version", expectedVersion)
                .set("user_name", appointment.getUserName())
                .set("phone", appointment.getPhone())
                .set("series_code", appointment.getSeriesCode())
                .set("dealership_code", appointment.getDealershipCode())
                .set("test_drive_date", appointment.getTestDriveDate())
                .set("slot_code", appointment.getSlotCode())
                .set("status", appointment.getStatus() == null ? null : appointment.getStatus().name())
                .set("sales_staff_id", appointment.getSalesStaffId())
                .set("remark", appointment.getRemark())
                .set("has_license", Boolean.TRUE.equals(appointment.getHasLicense()) ? 1 : 0)
                .set("origin_appointment_no", appointment.getOriginAppointmentNo())
                .set("cancel_reason", appointment.getCancelReason())
                .set("reminder_sent", Boolean.TRUE.equals(appointment.getReminderSent()) ? 1 : 0)
                .set("updated_at", appointment.getUpdatedAt())
                .set("version", expectedVersion + 1);
        int rows = appointmentMapper.update(null, wrapper);
        if (rows > 0) {
            appointment.setVersion(expectedVersion + 1);
        }
        return rows;
    }

    @Override
    public List<CrmTestDriveAppointment> findReminderCandidates(LocalDate fromDate, LocalDate toDate) {
        QueryWrapper<CrmTestDriveAppointmentPo> wrapper = new QueryWrapper<>();
        wrapper.eq("status", TestDriveAppointmentStatus.CONFIRMED.name())
                .eq("reminder_sent", 0)
                .between("test_drive_date", fromDate, toDate)
                .orderByAsc("test_drive_date")
                .orderByAsc("id");
        return appointmentMapper.selectList(wrapper).stream()
                .map(CrmConverter::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public int markReminderSent(String appointmentNo, int expectedVersion, Instant now) {
        UpdateWrapper<CrmTestDriveAppointmentPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("appointment_no", appointmentNo)
                .eq("version", expectedVersion)
                .eq("reminder_sent", 0)
                .set("reminder_sent", 1)
                .set("version", expectedVersion + 1)
                .set("updated_at", now);
        return appointmentMapper.update(null, wrapper);
    }
}
