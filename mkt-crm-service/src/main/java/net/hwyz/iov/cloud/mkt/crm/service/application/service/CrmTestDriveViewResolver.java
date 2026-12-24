package net.hwyz.iov.cloud.mkt.crm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.crm.service.application.assembler.CrmViewAssembler;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmPageView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveAppointmentView;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.CrmNotificationType;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmDealershipGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmVehicleSeriesGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmDealershipRef;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmNotificationMessage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmPage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointment;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmVehicleSeriesRef;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotRepository;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 预约单视图/通知展示信息解析：将门店/车系编码解析为名称、时段编码解析为时间段。
 * <p>
 * 主数据或时段不可用时回退编码，不阻塞预约列表/详情/通知主流程；批量场景按去重编码查询，避免 N+1。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CrmTestDriveViewResolver {

    private final CrmVehicleSeriesGateway vehicleSeriesGateway;
    private final CrmDealershipGateway dealershipGateway;
    private final CrmTestDriveSlotRepository slotRepository;

    /**
     * 预约单视图（含名称/时段展示）
     *
     * @param appointment 预约单
     * @return 视图
     */
    public CrmTestDriveAppointmentView toView(CrmTestDriveAppointment appointment) {
        if (appointment == null) {
            return null;
        }
        Display display = resolveDisplay(appointment, new HashMap<>(), new HashMap<>(), new HashMap<>());
        return CrmViewAssembler.toView(appointment,
                display.dealershipName, display.seriesName, display.slotTime);
    }

    /**
     * 分页预约单视图（批量解析名称/时段）
     *
     * @param page 领域分页
     * @return 分页视图
     */
    public CrmPageView<CrmTestDriveAppointmentView> toPage(CrmPage<CrmTestDriveAppointment> page) {
        List<CrmTestDriveAppointment> items = page.getItems() == null ? List.of() : page.getItems();
        Map<String, String> seriesNames = resolveSeriesNames(items);
        Map<String, String> dealershipNames = resolveDealershipNames(items);
        Map<String, String> slotTimes = resolveSlotTimes(items);
        List<CrmTestDriveAppointmentView> views = new ArrayList<>(items.size());
        for (CrmTestDriveAppointment item : items) {
            views.add(CrmViewAssembler.toView(item,
                    dealershipNames.getOrDefault(item.getDealershipCode(), item.getDealershipCode()),
                    seriesNames.getOrDefault(item.getSeriesCode(), item.getSeriesCode()),
                    slotTimes.getOrDefault(slotKey(item), item.getSlotCode())));
        }
        return CrmPageView.<CrmTestDriveAppointmentView>builder()
                .items(views)
                .total(page.getTotal())
                .page(page.getPage())
                .size(page.getSize())
                .build();
    }

    /**
     * 构建带名称/时段展示的通知消息
     *
     * @param type        通知类型
     * @param appointment 预约单
     * @param content     展示文案
     * @return 通知消息
     */
    public CrmNotificationMessage toNotification(CrmNotificationType type,
                                                 CrmTestDriveAppointment appointment, String content) {
        Display display = resolveDisplay(appointment, new HashMap<>(), new HashMap<>(), new HashMap<>());
        return CrmNotificationMessage.of(type, appointment,
                display.dealershipName, display.seriesName, display.slotTime, content);
    }

    private Display resolveDisplay(CrmTestDriveAppointment appointment,
                                   Map<String, String> seriesNames,
                                   Map<String, String> dealershipNames,
                                   Map<String, String> slotTimes) {
        String seriesName = resolveSeriesName(appointment.getSeriesCode(), seriesNames);
        String dealershipName = resolveDealershipName(appointment.getDealershipCode(), dealershipNames);
        String slotTime = resolveSlotTime(appointment, slotTimes);
        return new Display(dealershipName, seriesName, slotTime);
    }

    private Map<String, String> resolveSeriesNames(List<CrmTestDriveAppointment> items) {
        Map<String, String> map = new HashMap<>();
        for (CrmTestDriveAppointment item : items) {
            resolveSeriesName(item.getSeriesCode(), map);
        }
        return map;
    }

    private Map<String, String> resolveDealershipNames(List<CrmTestDriveAppointment> items) {
        Map<String, String> map = new HashMap<>();
        for (CrmTestDriveAppointment item : items) {
            resolveDealershipName(item.getDealershipCode(), map);
        }
        return map;
    }

    private Map<String, String> resolveSlotTimes(List<CrmTestDriveAppointment> items) {
        Map<String, String> map = new HashMap<>();
        for (CrmTestDriveAppointment item : items) {
            resolveSlotTime(item, map);
        }
        return map;
    }

    private String resolveSeriesName(String seriesCode, Map<String, String> cache) {
        if (!StringUtils.hasText(seriesCode)) {
            return "";
        }
        if (cache.containsKey(seriesCode)) {
            return cache.get(seriesCode);
        }
        String name = seriesCode;
        try {
            Optional<CrmVehicleSeriesRef> ref = vehicleSeriesGateway.findSeries(seriesCode);
            if (ref.isPresent() && StringUtils.hasText(ref.get().getName())) {
                name = ref.get().getName();
            }
        } catch (RuntimeException exception) {
            log.warn("解析车系名称失败，回退编码: seriesCode={}, cause={}", seriesCode, exception.getMessage());
        }
        cache.put(seriesCode, name);
        return name;
    }

    private String resolveDealershipName(String dealershipCode, Map<String, String> cache) {
        if (!StringUtils.hasText(dealershipCode)) {
            return "";
        }
        if (cache.containsKey(dealershipCode)) {
            return cache.get(dealershipCode);
        }
        String name = dealershipCode;
        try {
            Optional<CrmDealershipRef> ref = dealershipGateway.findDealership(dealershipCode);
            if (ref.isPresent() && StringUtils.hasText(ref.get().getName())) {
                name = ref.get().getName();
            }
        } catch (RuntimeException exception) {
            log.warn("解析门店名称失败，回退编码: dealershipCode={}, cause={}", dealershipCode, exception.getMessage());
        }
        cache.put(dealershipCode, name);
        return name;
    }

    private String resolveSlotTime(CrmTestDriveAppointment appointment, Map<String, String> cache) {
        String key = slotKey(appointment);
        if (cache.containsKey(key)) {
            return cache.get(key);
        }
        String slotTime = appointment.getSlotCode();
        try {
            Optional<CrmTestDriveSlot> slot = slotRepository.findBySlot(appointment.getDealershipCode(),
                    appointment.getTestDriveDate(), appointment.getSlotCode());
            if (slot.isPresent() && slot.get().getStartTime() != null && slot.get().getEndTime() != null) {
                slotTime = slot.get().getStartTime() + "-" + slot.get().getEndTime();
            }
        } catch (RuntimeException exception) {
            log.warn("解析时段展示失败，回退时段编码: appointmentNo={}, cause={}",
                    appointment.getAppointmentNo(), exception.getMessage());
        }
        cache.put(key, slotTime);
        return slotTime;
    }

    private String slotKey(CrmTestDriveAppointment appointment) {
        return appointment.getDealershipCode() + "|" + appointment.getTestDriveDate() + "|" + appointment.getSlotCode();
    }

    private static final class Display {
        private final String dealershipName;
        private final String seriesName;
        private final String slotTime;

        private Display(String dealershipName, String seriesName, String slotTime) {
            this.dealershipName = dealershipName;
            this.seriesName = seriesName;
            this.slotTime = slotTime;
        }
    }
}
