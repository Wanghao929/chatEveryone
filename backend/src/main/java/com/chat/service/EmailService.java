package com.chat.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    /**
     * 发送密码重置验证码邮件
     */
    public void sendResetCode(String toEmail, String code) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(toEmail);
            helper.setSubject("密码重置验证码 - ChatEveryone");
            helper.setText(buildEmailContent(code), true);

            mailSender.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException("邮件发送失败，请稍后重试", e);
        }
    }

    private String buildEmailContent(String code) {
        return """
                <div style="max-width:480px;margin:0 auto;padding:40px 20px;font-family:Arial,sans-serif;">
                    <h2 style="color:#2e7d32;text-align:center;">ChatEveryone 密码重置</h2>
                    <p style="color:#555;font-size:14px;">您正在申请重置密码，请使用以下验证码完成操作：</p>
                    <div style="text-align:center;margin:30px 0;">
                        <span style="display:inline-block;padding:14px 36px;background:#e8f5e9;
                                     border-radius:6px;font-size:28px;font-weight:bold;
                                     color:#2e7d32;letter-spacing:6px;">%s</span>
                    </div>
                    <p style="color:#999;font-size:12px;">
                        验证码 5 分钟内有效。如果您没有申请重置密码，请忽略此邮件。
                    </p>
                    <hr style="border:none;border-top:1px solid #eee;margin:30px 0;"/>
                    <p style="color:#bbb;font-size:11px;text-align:center;">
                        ChatEveryone 团队
                    </p>
                </div>
                """.formatted(code);
    }
}
