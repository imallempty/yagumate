package com.yagumate.yagumate.controller;

import com.yagumate.yagumate.service.CrawlingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/crawling")
public class CrawlingController {

    private final CrawlingService crawlingService;

    public CrawlingController(CrawlingService crawlingService){this.crawlingService = crawlingService;}

    @GetMapping("/games")
    public String crawlGames() {
        crawlingService.crawlGameSchedule();
        return "크롤링 완료!";
    }


}
