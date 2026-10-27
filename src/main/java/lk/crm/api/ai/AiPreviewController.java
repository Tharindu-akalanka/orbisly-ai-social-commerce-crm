package lk.crm.api.ai;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai")
public class AiPreviewController {
    private final MockAiAssistantService assistantService;

    public AiPreviewController(MockAiAssistantService assistantService) {
        this.assistantService = assistantService;
    }

    @PostMapping("/preview")
    public AiPreviewResponse preview(@Valid @RequestBody AiPreviewRequest request) {
        return assistantService.preview(request);
    }
}
