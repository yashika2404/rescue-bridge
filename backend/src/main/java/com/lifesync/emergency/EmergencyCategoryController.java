package com.lifesync.emergency;

import com.lifesync.common.ApiResponse;
import com.lifesync.emergency.EmergencyDtos.EmergencyCategoryDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class EmergencyCategoryController {

    private final EmergencyCategoryService categoryService;

    public EmergencyCategoryController(EmergencyCategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public ApiResponse<List<EmergencyCategoryDto>> listActive() {
        return ApiResponse.ok(categoryService.getActiveCategories());
    }
}
