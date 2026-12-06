package com.sfi.matrix.app.support.controller;

import cn.zhxu.bs.util.MapBuilder;
import cn.zhxu.bs.util.MapUtils;
import com.sfi.matrix.app.support.constant.SupportConstants;
import com.sfi.matrix.app.support.dto.ConfigVO;
import com.sfi.matrix.app.support.dto.MessageSendRequest;
import com.sfi.matrix.app.support.dto.MessageTemplateSaveRequest;
import com.sfi.matrix.app.support.entity.SysConfig;
import com.sfi.matrix.app.support.entity.SysMessage;
import com.sfi.matrix.app.support.entity.SysMessageTemplate;
import com.sfi.matrix.app.support.repository.SysConfigRepository;
import com.sfi.matrix.app.support.service.ConfigService;
import com.sfi.matrix.app.support.service.MessageService;
import com.sfi.matrix.app.support.service.MessageTemplateService;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.core.result.PageResult;
import com.sfi.matrix.boot.core.result.R;
import com.sfi.matrix.boot.data.search.query.SearchExecutor;
import com.sfi.matrix.boot.web.security.permission.RequirePerm;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.ArrayList;
import java.util.List;

/**
 * 消息中心管理接口：模板管理、消息记录、消息配置、发送驱动。
 *
 * @author lianghang
 */
@RequirePerm(SupportConstants.PERM_MESSAGE)
@RestController
@RequestMapping("/api/message")
public class MessageController {

    private static final String NOTIFY_GROUP_PREFIX = "conflux.notify.";

    private final MessageTemplateService templateService;
    private final MessageService messageService;
    private final ConfigService configService;
    private final SysConfigRepository configRepository;
    private final SearchExecutor searchExecutor;

    public MessageController(MessageTemplateService templateService, MessageService messageService,
                             ConfigService configService, SysConfigRepository configRepository,
                             SearchExecutor searchExecutor) {
        this.templateService = templateService;
        this.messageService = messageService;
        this.configService = configService;
        this.configRepository = configRepository;
        this.searchExecutor = searchExecutor;
    }

    // ==================== 模板管理 ====================

    @GetMapping("/template/list")
    public R<PageResult<SysMessageTemplate>> templateList(HttpServletRequest request) {
        MapBuilder params = MapUtils.flatBuilder(request.getParameterMap());
        return R.ok(searchExecutor.page(SysMessageTemplate.class, params));
    }

    @GetMapping("/template/get")
    public R<SysMessageTemplate> templateGet(@RequestParam Long id) {
        return R.ok(templateService.get(id));
    }

    @RequirePerm(SupportConstants.PERM_MESSAGE_SAVE)
    @PostMapping("/template/save")
    public R<SysMessageTemplate> templateSave(@Valid @RequestBody MessageTemplateSaveRequest req) {
        SysMessageTemplate t;
        if (req.getId() == null) {
            t = new SysMessageTemplate();
        } else {
            t = templateService.get(req.getId());
            if (t == null) {
                throw com.sfi.matrix.boot.core.exception.BizException.of(
                        com.sfi.matrix.boot.core.exception.GlobalErrorCode.NOT_FOUND, "模板不存在");
            }
        }
        t.setTemplateCode(req.getTemplateCode());
        t.setTemplateName(req.getTemplateName());
        t.setTemplateType(req.getTemplateType());
        t.setChannelContents(req.getChannelContents());
        t.setVariables(req.getVariables());
        t.setDefaultChannel(req.getDefaultChannel());
        t.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        t.setRemark(req.getRemark());
        if (req.getId() == null) {
            t.setTenantId(LoginContext.currentTenantIdOrNull());
        }
        return R.ok(templateService.saveTemplate(t));
    }

    @RequirePerm(SupportConstants.PERM_MESSAGE_SAVE)
    @PostMapping("/template/delete")
    public R<Integer> templateDelete(@RequestParam Long id) {
        templateService.delete(id);
        return R.ok(1);
    }

    // ==================== 消息记录 ====================

    @GetMapping("/list")
    public R<PageResult<SysMessage>> list(HttpServletRequest request) {
        MapBuilder params = MapUtils.flatBuilder(request.getParameterMap());
        return R.ok(searchExecutor.page(SysMessage.class, params));
    }

    /** 手动发送消息（入队，由 job 驱动发送）。 */
    @RequirePerm(SupportConstants.PERM_MESSAGE_SAVE)
    @PostMapping("/send")
    public R<Integer> send(@Valid @RequestBody MessageSendRequest req) {
        MessageService.SendRequest sr = new MessageService.SendRequest()
                .setTemplateCode(req.getTemplateCode())
                .setParams(req.getParams())
                .setRecipients(req.getRecipients())
                .setChannels(req.getChannels())
                .setBizId(req.getBizId())
                .setConfigId(req.getConfigId());
        return R.ok(messageService.enqueue(sr));
    }

    /** 重发失败消息。 */
    @RequirePerm(SupportConstants.PERM_MESSAGE_SAVE)
    @PostMapping("/retry")
    public R<Integer> retry(@RequestParam Long id) {
        return R.ok(messageService.retry(id));
    }

    /** 手动触发一次发送驱动（便于验证，不等 cron）。 */
    @RequirePerm(SupportConstants.PERM_MESSAGE_SAVE)
    @PostMapping("/trigger")
    public R<Integer> trigger(@RequestParam(required = false, defaultValue = "100") int limit) {
        return R.ok(messageService.processPending(limit));
    }

    // ==================== 消息配置（conflux.notify.*，走 config 表）====================

    /**
     * 渠道配置列表：从 config 表读 conflux.notify.* 分组（与文件配置同模式）。
     * 敏感凭证经 ConfigService.toVO 出口脱敏（needEncrypt 项显示 ******）；
     * 新增/修改配置走已有的参数配置接口（group=conflux.notify.{configId}, key=channelCode）。
     */
    @GetMapping("/config/list")
    public R<List<ConfigVO>> configList() {
        List<SysConfig> rows = configRepository.findByConfigGroupStartingWithAndDeletedFalse(NOTIFY_GROUP_PREFIX);
        List<ConfigVO> result = new ArrayList<>();
        for (SysConfig c : rows) {
            result.add(configService.toVO(c));
        }
        return R.ok(result);
    }
}
