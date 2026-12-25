package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.controller.mpt;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.audit.annotation.Log;
import net.hwyz.iov.cloud.framework.audit.enums.BusinessType;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.assembler.CrmWebAssembler;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.support.OperatorResolver;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmSlotBatchRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmSlotOverrideRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmSlotRollRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmSlotRuleRequest;
import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.vo.request.CrmSlotTemplateRequest;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmDealershipView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmPageView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotGenerationPreviewView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotGenerationResultView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotRuleView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotTemplateDetailView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmSlotTemplateView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmVehicleSeriesView;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveMetaAppService;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveSlotGenerationAppService;
import net.hwyz.iov.cloud.mkt.crm.service.application.service.CrmTestDriveSlotTemplateAppService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 试驾时段模板与自动生成管理后台 API（MKT-CRM-DSN-CR-002 §5.2）。
 * <p>
 * 权限点：GET 类复用 mkt:crm:query，写类复用 mkt:crm:manage。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/crm/v1/test-drive")
public class MptCrmTestDriveSlotController {

    private final CrmTestDriveSlotTemplateAppService templateAppService;
    private final CrmTestDriveSlotGenerationAppService generationAppService;
    private final CrmTestDriveMetaAppService metaAppService;

    /**
     * 端点 1：模板分页列表（含规则数量，不含规则明细）
     *
     * @param dealershipCode 门店（可空）
     * @param weekday        星期 0..7（可空）
     * @param status         状态（可空）
     * @param page           页码（0 基）
     * @param size           页大小
     * @return 分页模板视图
     */
    @RequiresPermissions("mkt:crm:query")
    @GetMapping("/slot-templates")
    public ApiResponse<CrmPageView<CrmSlotTemplateView>> listTemplates(
            @RequestParam(value = "dealershipCode", required = false) String dealershipCode,
            @RequestParam(value = "weekday", required = false) Integer weekday,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(templateAppService.listTemplates(dealershipCode, weekday, status, page, size));
    }

    /**
     * 端点 2：模板详情（含规则列表）
     *
     * @param id 主键
     * @return 模板详情
     */
    @RequiresPermissions("mkt:crm:query")
    @GetMapping("/slot-templates/{id}")
    public ApiResponse<CrmSlotTemplateDetailView> getTemplate(@PathVariable("id") Long id) {
        return ApiResponse.ok(templateAppService.getTemplate(id));
    }

    /**
     * 端点 3：新增模板
     *
     * @param request 模板请求
     * @return 模板视图
     */
    @Log(title = "试驾时段模板管理", businessType = BusinessType.INSERT)
    @RequiresPermissions("mkt:crm:manage")
    @PostMapping("/slot-templates")
    public ApiResponse<CrmSlotTemplateView> createTemplate(@RequestBody CrmSlotTemplateRequest request) {
        return ApiResponse.ok(templateAppService.createTemplate(
                CrmWebAssembler.toSlotTemplateCmd(null, request, OperatorResolver.currentOperator())));
    }

    /**
     * 端点 4：更新模板
     *
     * @param id      主键
     * @param request 模板请求
     * @return 模板视图
     */
    @Log(title = "试驾时段模板管理", businessType = BusinessType.UPDATE)
    @RequiresPermissions("mkt:crm:manage")
    @PutMapping("/slot-templates/{id}")
    public ApiResponse<CrmSlotTemplateView> updateTemplate(
            @PathVariable("id") Long id,
            @RequestBody CrmSlotTemplateRequest request) {
        return ApiResponse.ok(templateAppService.updateTemplate(
                CrmWebAssembler.toSlotTemplateCmd(id, request, OperatorResolver.currentOperator())));
    }

    /**
     * 端点 5：删除模板（已生成时段行保留）
     *
     * @param id 主键
     * @return 空响应
     */
    @Log(title = "试驾时段模板管理", businessType = BusinessType.DELETE)
    @RequiresPermissions("mkt:crm:manage")
    @DeleteMapping("/slot-templates/{id}")
    public ApiResponse<Void> deleteTemplate(@PathVariable("id") Long id) {
        templateAppService.deleteTemplate(id, OperatorResolver.currentOperator());
        return ApiResponse.ok();
    }

    /**
     * 端点 6：新增规则
     *
     * @param id      模板主键
     * @param request 规则请求
     * @return 规则视图
     */
    @Log(title = "试驾时段规则管理", businessType = BusinessType.INSERT)
    @RequiresPermissions("mkt:crm:manage")
    @PostMapping("/slot-templates/{id}/rules")
    public ApiResponse<CrmSlotRuleView> createRule(
            @PathVariable("id") Long id,
            @RequestBody CrmSlotRuleRequest request) {
        return ApiResponse.ok(templateAppService.createRule(id,
                CrmWebAssembler.toSlotRuleCmd(null, request, OperatorResolver.currentOperator())));
    }

    /**
     * 端点 7：更新规则
     *
     * @param id      规则主键
     * @param request 规则请求
     * @return 规则视图
     */
    @Log(title = "试驾时段规则管理", businessType = BusinessType.UPDATE)
    @RequiresPermissions("mkt:crm:manage")
    @PutMapping("/slot-rules/{id}")
    public ApiResponse<CrmSlotRuleView> updateRule(
            @PathVariable("id") Long id,
            @RequestBody CrmSlotRuleRequest request) {
        return ApiResponse.ok(templateAppService.updateRule(
                CrmWebAssembler.toSlotRuleCmd(id, request, OperatorResolver.currentOperator())));
    }

    /**
     * 端点 8：删除规则（已生成时段行保留）
     *
     * @param id 规则主键
     * @return 空响应
     */
    @Log(title = "试驾时段规则管理", businessType = BusinessType.DELETE)
    @RequiresPermissions("mkt:crm:manage")
    @DeleteMapping("/slot-rules/{id}")
    public ApiResponse<Void> deleteRule(@PathVariable("id") Long id) {
        templateAppService.deleteRule(id, OperatorResolver.currentOperator());
        return ApiResponse.ok();
    }

    /**
     * 端点 9：批量预览（不写数据）
     *
     * @param request 批量请求
     * @return 预览统计与明细
     */
    @RequiresPermissions("mkt:crm:query")
    @PostMapping("/slots/batch/preview")
    public ApiResponse<CrmSlotGenerationPreviewView> previewBatch(@RequestBody CrmSlotBatchRequest request) {
        return ApiResponse.ok(generationAppService.preview(
                CrmWebAssembler.toSlotBatchCmd(request, OperatorResolver.currentOperator())));
    }

    /**
     * 端点 10：批量生成（幂等）
     *
     * @param request 批量请求
     * @return 生成统计与明细
     */
    @Log(title = "试驾时段批量生成", businessType = BusinessType.INSERT)
    @RequiresPermissions("mkt:crm:manage")
    @PostMapping("/slots/batch/generate")
    public ApiResponse<CrmSlotGenerationResultView> generateBatch(@RequestBody CrmSlotBatchRequest request) {
        return ApiResponse.ok(generationAppService.generate(
                CrmWebAssembler.toSlotBatchCmd(request, OperatorResolver.currentOperator())));
    }

    /**
     * 端点 11：手工触发滚动生成（窗口 [today+1, today+days]）
     *
     * @param request 滚动请求（可空）
     * @return 生成统计与明细
     */
    @Log(title = "试驾时段滚动生成", businessType = BusinessType.INSERT)
    @RequiresPermissions("mkt:crm:manage")
    @PostMapping("/slots/roll")
    public ApiResponse<CrmSlotGenerationResultView> roll(
            @RequestBody(required = false) CrmSlotRollRequest request) {
        return ApiResponse.ok(generationAppService.roll(
                CrmWebAssembler.toSlotRollCmd(request, OperatorResolver.currentOperator())));
    }

    /**
     * 端点 12：例外覆盖（CLOSE / ADJUST_QUOTA / ADD_TEMP / ENABLE）
     *
     * @param request 覆盖请求
     * @return 时段配额视图
     */
    @Log(title = "试驾时段例外覆盖", businessType = BusinessType.UPDATE,
            excludeParamNames = {"remark"})
    @RequiresPermissions("mkt:crm:manage")
    @PostMapping("/slots/overrides")
    public ApiResponse<CrmTestDriveSlotView> overrideSlot(@RequestBody CrmSlotOverrideRequest request) {
        return ApiResponse.ok(generationAppService.override(
                CrmWebAssembler.toSlotOverrideCmd(request, OperatorResolver.currentOperator())));
    }

    /**
     * 端点 13：门店下拉（透传 EDD-ORG）
     *
     * @param serviceType  服务类型（可空）
     * @param provinceCode 省 code（可空）
     * @param cityCode     市 code（可空）
     * @return 门店列表
     */
    @RequiresPermissions("mkt:crm:query")
    @GetMapping("/meta/dealerships")
    public ApiResponse<List<CrmDealershipView>> dealerships(
            @RequestParam(value = "serviceType", required = false) String serviceType,
            @RequestParam(value = "provinceCode", required = false) String provinceCode,
            @RequestParam(value = "cityCode", required = false) String cityCode) {
        return ApiResponse.ok(metaAppService.listDealerships(serviceType, provinceCode, cityCode));
    }

    /**
     * 端点 14：车系列表（透传 EDD-MDM 主数据，响应视图 CrmVehicleSeriesView{code,name}）
     *
     * @param brandCode 品牌 code（可空）
     * @return 车系列表
     */
    @RequiresPermissions("mkt:crm:query")
    @GetMapping("/meta/series")
    public ApiResponse<List<CrmVehicleSeriesView>> series(
            @RequestParam(value = "brandCode", required = false) String brandCode) {
        return ApiResponse.ok(metaAppService.listSeries(brandCode));
    }
}
