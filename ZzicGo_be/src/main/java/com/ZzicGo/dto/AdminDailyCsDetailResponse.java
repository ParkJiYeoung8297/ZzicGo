package com.ZzicGo.dto;

import java.util.List;
import com.ZzicGo.dto.DailyCsDto.QuestionView;

public record AdminDailyCsDetailResponse(AdminDailyCsDayResponse summary, String introduction,
        String review, List<QuestionView> questions) {
}
