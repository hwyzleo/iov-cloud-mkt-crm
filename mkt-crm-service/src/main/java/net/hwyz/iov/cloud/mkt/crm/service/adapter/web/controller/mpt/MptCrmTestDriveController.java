package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.controller.mpt;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.audit.annotation.Log;
import net.hwyz.iov.cloud.framework.audit.enums.BusinessType;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.assembler.CrmWebAssembler;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.support.OperatorResolver;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmTestDriveActionRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmTestDriveSlotRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmTestDriveVehicleRequest;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmPageView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveAppointmentView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveVehicleView;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveAdminAppService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * 预约试驾管理后台 API（US-004 / US-005）。
 * <p>
 * 权限点：mkt:crm:query 查询类；mkt:crm:manage 预约动作与试驾车/时段配额配置。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/crm/v1/test-drive")
public class MptCrmTestDriveController {

    private final CrmTestDriveAdminAppService adminAppService;

    /**
     * 预约单分页列表（状态/门店/日期筛选）
     *
     * @param status         状态（可空）
     * @param dealershipCode 门店（可空）
     * @param testDriveDate  试驾日期（可空）
     * @param page           页码
     * @param size           页大小
     * @return 预约分页
     */
    @RequiresPermissions("mkt:crm:query")
    @GetMapping("/appointments")
    public ApiResponse<CrmPageView<CrmTestDriveAppointmentView>> listAppointments(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "dealershipCode", required = false) String dealershipCode,
            @RequestParam(value = "testDriveDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate testDriveDate,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(adminAppService.searchAppointments(
                status, dealershipCode, testDriveDate, page, size));
    }

    /**
     * 确认预约并分配销售顾问
     *
     * @param appointmentNo 预约单号
     * @param request       销售顾问
     * @return 预约单视图
     */
    @Log(title = "试驾预约管理", businessType = BusinessType.UPDATE)
    @RequiresPermissions("mkt:crm:manage")
    @PostMapping("/appointments/{appointmentNo}/action/confirm")
    public ApiResponse<CrmTestDriveAppointmentView> confirm(
            @PathVariable("appointmentNo") String appointmentNo,
            @RequestBody(required = false) CrmTestDriveActionRequest request) {
        return ApiResponse.ok(adminAppService.confirm(
                CrmWebAssembler.toActionCmd(appointmentNo, request, OperatorResolver.currentOperator())));
    }

    /**
     * 标记完成
     *
     * @param appointmentNo 预约单号
     * @return 预约单视图
     */
    @Log(title = "试驾预约管理", businessType = BusinessType.UPDATE)
    @RequiresPermissions("mkt:crm:manage")
    @PostMapping("/appointments/{appointmentNo}/action/complete")
    public ApiResponse<CrmTestDriveAppointmentView> complete(@PathVariable("appointmentNo") String appointmentNo) {
        return ApiResponse.ok(adminAppService.complete(
                CrmWebAssembler.toActionCmd(appointmentNo, null, OperatorResolver.currentOperator())));
    }

    /**
     * 标记爽约
     *
     * @param appointmentNo 预约单号
     * @return 预约单视图
     */
    @Log(title = "试驾预约管理", businessType = BusinessType.UPDATE)
    @RequiresPermissions("mkt:crm:manage")
    @PostMapping("/appointments/{appointmentNo}/action/no-show")
    public ApiResponse<CrmTestDriveAppointmentView> noShow(@PathVariable("appointmentNo") String appointmentNo) {
        return ApiResponse.ok(adminAppService.noShow(
                CrmWebAssembler.toActionCmd(appointmentNo, null, OperatorResolver.currentOperator())));
    }

    /**
     * 后台取消
     *
     * @param appointmentNo 预约单号
     * @param request       取消原因（可空）
     * @return 预约单视图
     */
    @Log(title = "试驾预约管理", businessType = BusinessType.UPDATE)
    @RequiresPermissions("mkt:crm:manage")
    @PostMapping("/appointments/{appointmentNo}/action/cancel")
    public ApiResponse<CrmTestDriveAppointmentView> cancel(
            @PathVariable("appointmentNo") String appointmentNo,
            @RequestBody(required = false) CrmTestDriveActionRequest request) {
        return ApiResponse.ok(adminAppService.cancel(
                CrmWebAssembler.toActionCmd(appointmentNo, request, OperatorResolver.currentOperator())));
    }

    /**
     * 试驾车资源分页列表
     *
     * @param dealershipCode 门店（可空）
     * @param seriesCode     车系（可空）
     * @param status         状态（可空）
     * @param page           页码
     * @param size           页大小
     * @return 分页视图
     */
    @RequiresPermissions("mkt:crm:query")
    @GetMapping("/vehicles")
    public ApiResponse<CrmPageView<CrmTestDriveVehicleView>> listVehicles(
            @RequestParam(value = "dealershipCode", required = false) String dealershipCode,
            @RequestParam(value = "seriesCode", required = false) String seriesCode,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(adminAppService.listVehicles(dealershipCode, seriesCode, status, page, size));
    }

    /**
     * 试驾车资源详情
     *
     * @param id 主键
     * @return 视图
     */
    @RequiresPermissions("mkt:crm:query")
    @GetMapping("/vehicles/{id}")
    public ApiResponse<CrmTestDriveVehicleView> getVehicle(@PathVariable("id") Long id) {
        return ApiResponse.ok(adminAppService.getVehicle(id));
    }

    /**
     * 新增试驾车资源
     *
     * @param request 配置请求
     * @return 视图
     */
    @Log(title = "试驾车资源管理", businessType = BusinessType.INSERT)
    @RequiresPermissions("mkt:crm:manage")
    @PostMapping("/vehicles")
    public ApiResponse<CrmTestDriveVehicleView> createVehicle(@RequestBody CrmTestDriveVehicleRequest request) {
        return ApiResponse.ok(adminAppService.createVehicle(
                CrmWebAssembler.toVehicleCmd(null, request, OperatorResolver.currentOperator())));
    }

    /**
     * 更新试驾车资源
     *
     * @param id      主键
     * @param request 配置请求
     * @return 视图
     */
    @Log(title = "试驾车资源管理", businessType = BusinessType.UPDATE)
    @RequiresPermissions("mkt:crm:manage")
    @PutMapping("/vehicles/{id}")
    public ApiResponse<CrmTestDriveVehicleView> updateVehicle(
            @PathVariable("id") Long id,
            @RequestBody CrmTestDriveVehicleRequest request) {
        return ApiResponse.ok(adminAppService.updateVehicle(
                CrmWebAssembler.toVehicleCmd(id, request, OperatorResolver.currentOperator())));
    }

    /**
     * 删除试驾车资源
     *
     * @param id 主键
     * @return 空响应
     */
    @Log(title = "试驾车资源管理", businessType = BusinessType.DELETE)
    @RequiresPermissions("mkt:crm:manage")
    @DeleteMapping("/vehicles/{id}")
    public ApiResponse<Void> deleteVehicle(@PathVariable("id") Long id) {
        adminAppService.deleteVehicle(id);
        return ApiResponse.ok();
    }

    /**
     * 时段配额分页列表
     *
     * @param dealershipCode 门店（可空）
     * @param testDriveDate  试驾日期（可空）
     * @param page           页码
     * @param size           页大小
     * @return 分页视图
     */
    @RequiresPermissions("mkt:crm:query")
    @GetMapping("/slots")
    public ApiResponse<CrmPageView<CrmTestDriveSlotView>> listSlots(
            @RequestParam(value = "dealershipCode", required = false) String dealershipCode,
            @RequestParam(value = "testDriveDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate testDriveDate,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(adminAppService.listSlots(dealershipCode, testDriveDate, page, size));
    }

    /**
     * 时段配额详情
     *
     * @param id 主键
     * @return 视图
     */
    @RequiresPermissions("mkt:crm:query")
    @GetMapping("/slots/{id}")
    public ApiResponse<CrmTestDriveSlotView> getSlot(@PathVariable("id") Long id) {
        return ApiResponse.ok(adminAppService.getSlot(id));
    }

    /**
     * 新增时段配额
     *
     * @param request 配置请求
     * @return 视图
     */
    @Log(title = "试驾时段配额管理", businessType = BusinessType.INSERT)
    @RequiresPermissions("mkt:crm:manage")
    @PostMapping("/slots")
    public ApiResponse<CrmTestDriveSlotView> createSlot(@RequestBody CrmTestDriveSlotRequest request) {
        return ApiResponse.ok(adminAppService.createSlot(
                CrmWebAssembler.toSlotCmd(null, request, OperatorResolver.currentOperator())));
    }

    /**
     * 更新时段配额
     *
     * @param id      主键
     * @param request 配置请求
     * @return 视图
     */
    @Log(title = "试驾时段配额管理", businessType = BusinessType.UPDATE)
    @RequiresPermissions("mkt:crm:manage")
    @PutMapping("/slots/{id}")
    public ApiResponse<CrmTestDriveSlotView> updateSlot(
            @PathVariable("id") Long id,
            @RequestBody CrmTestDriveSlotRequest request) {
        return ApiResponse.ok(adminAppService.updateSlot(
                CrmWebAssembler.toSlotCmd(id, request, OperatorResolver.currentOperator())));
    }

    /**
     * 删除时段配额
     *
     * @param id 主键
     * @return 空响应
     */
    @Log(title = "试驾时段配额管理", businessType = BusinessType.DELETE)
    @RequiresPermissions("mkt:crm:manage")
    @DeleteMapping("/slots/{id}")
    public ApiResponse<Void> deleteSlot(@PathVariable("id") Long id) {
        adminAppService.deleteSlot(id);
        return ApiResponse.ok();
    }
}
