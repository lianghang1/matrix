package com.sfi.matrix.app.support.service;

import com.sfi.conflux.notify.api.NotificationSendResult;
import com.sfi.conflux.notify.engine.NotificationGateway;
import com.sfi.matrix.app.support.entity.SysMessage;
import com.sfi.matrix.app.support.entity.SysMessageTemplate;
import com.sfi.matrix.app.support.entity.SysUserMessage;
import com.sfi.matrix.app.support.repository.SysMessageRepository;
import com.sfi.matrix.app.support.repository.SysUserMessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 消息中心编排单测（Mockito）：入队幂等、站内信发送落库、状态回写、失败重试退避。
 *
 * @author lianghang
 */
class MessageServiceTest {

    private SysMessageRepository messageRepository;
    private SysUserMessageRepository userMessageRepository;
    private MessageTemplateService templateService;
    private ThirdPartyMessageFactory messageFactory;
    private NotificationGateway notificationGateway;
    private MessageService service;

    @BeforeEach
    void setUp() {
        messageRepository = mock(SysMessageRepository.class);
        userMessageRepository = mock(SysUserMessageRepository.class);
        templateService = mock(MessageTemplateService.class);
        messageFactory = mock(ThirdPartyMessageFactory.class);
        notificationGateway = mock(NotificationGateway.class);
        service = new MessageService(messageRepository, userMessageRepository,
                templateService, messageFactory, notificationGateway);
    }

    private SysMessageTemplate template() {
        SysMessageTemplate t = new SysMessageTemplate();
        t.setTemplateCode("TEST_TPL");
        t.setStatus(1);
        t.setDefaultChannel("inbox");
        return t;
    }

    @Test
    void 入队生成待发消息() {
        when(templateService.resolve("TEST_TPL")).thenReturn(template());
        when(templateService.render(any(), eq("inbox"), anyMap()))
                .thenReturn(new MessageTemplateService.Rendered("标题", "正文"));
        when(messageRepository.findByBizIdAndChannelCodeAndRecipientAndDeletedFalse(anyString(), anyString(), anyString()))
                .thenReturn(Optional.empty());

        MessageService.SendRequest req = new MessageService.SendRequest()
                .setTemplateCode("TEST_TPL").setBizId("BIZ-1")
                .setRecipients(Collections.singletonList("1001"));
        int n = service.enqueue(req);

        assertEquals(1, n);
        ArgumentCaptor<SysMessage> cap = ArgumentCaptor.forClass(SysMessage.class);
        verify(messageRepository, times(1)).save(cap.capture());
        SysMessage saved = cap.getValue();
        assertEquals("PENDING", saved.getStatus());
        assertEquals("inbox", saved.getChannelCode());
        assertEquals("1001", saved.getRecipient());
        assertEquals("标题", saved.getTitle());
    }

    @Test
    void 幂等跳过重复入队() {
        when(templateService.resolve("TEST_TPL")).thenReturn(template());
        when(templateService.render(any(), eq("inbox"), anyMap()))
                .thenReturn(new MessageTemplateService.Rendered("标题", "正文"));
        when(messageRepository.findByBizIdAndChannelCodeAndRecipientAndDeletedFalse("BIZ-2", "inbox", "1001"))
                .thenReturn(Optional.of(new SysMessage()));

        MessageService.SendRequest req = new MessageService.SendRequest()
                .setTemplateCode("TEST_TPL").setBizId("BIZ-2")
                .setRecipients(Collections.singletonList("1001"));
        int n = service.enqueue(req);

        assertEquals(0, n);
        verify(messageRepository, never()).save(any());
    }

    @Test
    void 驱动发送站内信并回写成功() {
        SysMessage m = new SysMessage();
        m.setId(1L);
        m.setStatus("SENDING");
        m.setChannelCode("inbox");
        m.setBizId("BIZ-3");
        m.setRecipient("1001");
        m.setTitle("标题");
        m.setContent("正文");
        m.setTemplateCode("TEST_TPL");
        when(messageRepository.findByStatusAndDeletedFalseOrderByIdAsc("PENDING"))
                .thenReturn(Collections.singletonList(m));
        when(messageRepository.claim(eq(1L), any(LocalDateTime.class))).thenReturn(1);

        int processed = service.processPending(10);

        assertEquals(1, processed);
        verify(userMessageRepository, times(1)).save(any(SysUserMessage.class));
        ArgumentCaptor<SysMessage> cap = ArgumentCaptor.forClass(SysMessage.class);
        verify(messageRepository, times(1)).save(cap.capture());
        assertEquals("SUCCESS", cap.getValue().getStatus());
        assertNotNull(cap.getValue().getSentTime());
    }

    @Test
    void 第三方发送失败进入退避重试() {
        SysMessage m = new SysMessage();
        m.setId(2L);
        m.setStatus("SENDING");
        m.setChannelCode("feishu");
        m.setRecipient("open123");
        m.setConfigId("default");
        m.setRetryCount(0);
        m.setMaxRetry(3);
        when(messageRepository.findByStatusAndDeletedFalseOrderByIdAsc("PENDING"))
                .thenReturn(Collections.singletonList(m));
        when(messageRepository.claim(eq(2L), any(LocalDateTime.class))).thenReturn(1);
        when(notificationGateway.send(anyString(), any())).thenReturn(
                new NotificationSendResult().setSuccess(false).setError("mock fail"));

        int processed = service.processPending(10);

        assertEquals(1, processed);
        ArgumentCaptor<SysMessage> cap = ArgumentCaptor.forClass(SysMessage.class);
        verify(messageRepository, times(1)).save(cap.capture());
        assertEquals("PENDING", cap.getValue().getStatus());
        assertEquals(1, cap.getValue().getRetryCount());
        assertNotNull(cap.getValue().getNextSendTime());
        assertTrue(cap.getValue().getFailReason().contains("mock fail"));
    }
}
