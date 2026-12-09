package com.lifesync.volunteer;

import com.lifesync.common.ApiResponse;
import com.lifesync.volunteer.VolunteerDtos.SkillDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/skills")
public class SkillController {

    private final VolunteerService volunteerService;

    public SkillController(VolunteerService volunteerService) {
        this.volunteerService = volunteerService;
    }

    @GetMapping
    public ApiResponse<List<SkillDto>> listSkills() {
        return ApiResponse.ok(volunteerService.getAllSkills());
    }
}
