package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.controller.mobile;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresLogin;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.assembler.CrmWebAssembler;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmTestDriveActionRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmTestDriveCreateRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmTestDriveRescheduleRequest;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmDealershipView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmPageView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveAppointmentView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmVehicleSeriesView;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveAppService;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveMetaAppService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 预约试驾手机端 API（US-001 / US-002 / US-003 / US-005）。
 * <p>
 * 全部端点要求登录（@RequiresLogin），用户身份只取安全上下文。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequiresLogin
@RequestMapping("/api/mobile/crm/v1/test-drive")
public class MobileCrmTestDriveController {

    private final CrmTestDriveAppService testDriveAppService;
    private final CrmTestDriveMetaAppService metaAppService;

    /**
     * 创建预约
     *
     * @param request 预约请求
     * @return 预约单视图
     */
    @PostMapping("/appointments")
    public ApiResponse<CrmTestDriveAppointmentView> create(@RequestBody CrmTestDriveCreateRequest request) {
        return ApiResponse.ok(testDriveAppService.create(
                CrmWebAssembler.toCreateCmd(request, SecurityContextHolder.getUserId())));
    }

    /**
     * 我的预约分页
     *
     * @param page 页码
     * @param size 页大小
     * @return 预约分页
     */
    @GetMapping("/appointments")
    public ApiResponse<CrmPageView<CrmTestDriveAppointmentView>> list(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(testDriveAppService.listMine(SecurityContextHolder.getUserId(), page, size));
    }

    /**
     * 预约详情
     *
     * @param appointmentNo 预约单号
     * @return 预约单视图
     */
    @GetMapping("/appointments/{appointmentNo}")
    public ApiResponse<CrmTestDriveAppointmentView> detail(@PathVariable("appointmentNo") String appointmentNo) {
        return ApiResponse.ok(testDriveAppService.detail(SecurityContextHolder.getUserId(), appointmentNo));
    }

    /**
     * 取消预约
     *
     * @param appointmentNo 预约单号
     * @param request       取消原因（可空）
     * @return 预约单视图
     */
    @PostMapping("/appointments/{appointmentNo}/action/cancel")
    public ApiResponse<CrmTestDriveAppointmentView> cancel(
            @PathVariable("appointmentNo") String appointmentNo,
            @RequestBody(required = false) CrmTestDriveActionRequest request) {
        String reason = request == null ? null : request.getCancelReason();
        return ApiResponse.ok(testDriveAppService.cancel(
                SecurityContextHolder.getUserId(), appointmentNo, reason));
    }

    /**
     * 改期
     *
     * @param appointmentNo 原预约单号
     * @param request       改期请求
     * @return 新预约单视图
     */
    @PostMapping("/appointments/{appointmentNo}/action/reschedule")
    public ApiResponse<CrmTestDriveAppointmentView> reschedule(
            @PathVariable("appointmentNo") String appointmentNo,
            @RequestBody CrmTestDriveRescheduleRequest request) {
        return ApiResponse.ok(testDriveAppService.reschedule(
                CrmWebAssembler.toRescheduleCmd(appointmentNo, request, SecurityContextHolder.getUserId())));
    }

    /**
     * 门店列表（透传 EDD-ORG）
     *
     * @param serviceType  服务类型（可空，默认 S）
     * @param provinceCode 省 code（可空）
     * @param cityCode     市 code（可空）
     * @return 门店列表
     */
    @GetMapping("/meta/dealerships")
    public ApiResponse<List<CrmDealershipView>> dealerships(
            @RequestParam(value = "serviceType", required = false) String serviceType,
            @RequestParam(value = "provinceCode", required = false) String provinceCode,
            @RequestParam(value = "cityCode", required = false) String cityCode) {
        return ApiResponse.ok(metaAppService.listDealerships(serviceType, provinceCode, cityCode));
    }

    /**
     * 车系列表（透传 EDD-MDM）
     *
     * @param brandCode 品牌 code（可空）
     * @return 车系列表
     */
    @GetMapping("/meta/series")
    public ApiResponse<List<CrmVehicleSeriesView>> series(
            @RequestParam(value = "brandCode", required = false) String brandCode) {
        return ApiResponse.ok(metaAppService.listSeries(brandCode));
    }

    /**
     * 可用时段列表（配额 + 剩余数量）
     *
     * @param dealershipCode 门店 code
     * @param testDriveDate  试驾日期
     * @return 时段列表
     */
    @GetMapping("/meta/slots")
    public ApiResponse<List<CrmTestDriveSlotView>> slots(
            @RequestParam("dealershipCode") String dealershipCode,
            @RequestParam("testDriveDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate testDriveDate) {
        return ApiResponse.ok(metaAppService.listSlots(dealershipCode, testDriveDate));
    }
}
