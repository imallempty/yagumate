package com.yagumate.yagumate.service;

import com.yagumate.yagumate.entity.Game;
import com.yagumate.yagumate.repository.GameRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CrawlingService {

    private final GameRepository gameRepository;

    @Transactional
    public void crawlGameSchedule() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");

        WebDriver driver = new ChromeDriver(options);

        try {
            // Step 1. 게임센터에서 오늘 실시간 스코어 먼저 수집
            Map<String, int[]> todayScores = new HashMap<>();
            driver.get("https://www.koreabaseball.com/Schedule/GameCenter/Main.aspx");
            Thread.sleep(3000);

            String bodyText = driver.findElement(By.tagName("body")).getText();
            String[] lines = bodyText.split("\n");

            String currentStadium = "";
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i].trim();

                if (line.contains("18:30") || line.contains("14:00") || line.contains("17:00")) {
                    currentStadium = line.replaceAll("\\d{2}:\\d{2}", "").trim();
                }

                if (line.equals("VS") && !currentStadium.isEmpty()) {
                    try {
                        int homeScore = Integer.parseInt(lines[i - 1].trim());
                        int awayScore = Integer.parseInt(lines[i + 1].trim());
                        todayScores.put(currentStadium, new int[]{homeScore, awayScore});
                        System.out.println("게임센터: " + currentStadium + " " + homeScore + ":" + awayScore);
                    } catch (Exception ignored) {
                    }
                }
            }

            // Step 2. 오늘 이후 데이터 삭제 후 다시 저장
            gameRepository.deleteByDateGreaterThanEqual(LocalDate.now());

            // Step 3. 경기 일정 크롤링
            int month = LocalDate.now().getMonthValue();
            int nextMonth = month == 12 ? 1 : month + 1;
            int nextYear = month == 12 ? 2027 : 2026;

            for (int m : new int[]{month, nextMonth}) {
                int year = (m == nextMonth && month == 12) ? nextYear : 2026;
                driver.get("https://www.koreabaseball.com/Schedule/Schedule.aspx?seriesId=0&year=" + year + "&month=" + m);
                Thread.sleep(2000);

                List<WebElement> rows = driver.findElements(By.cssSelector("table.tbl tbody tr"));
                String currentDate = "";
                for (WebElement row : rows) {
                    List<WebElement> cols = row.findElements(By.tagName("td"));
                    if (cols.isEmpty()) continue;

                    String time, matchText, stadium;

                    if (cols.size() == 9) {
                        currentDate = cols.get(0).getText().trim().substring(0, 5);
                        time = cols.get(1).getText().trim();
                        matchText = cols.get(2).getText().trim();
                        stadium = cols.get(7).getText().trim();
                    } else {
                        time = cols.get(0).getText().trim();
                        matchText = cols.get(1).getText().trim();
                        stadium = cols.get(6).getText().trim();
                    }

                    if (matchText.isEmpty() || !matchText.contains("vs")) continue;

                    String[] vsSplit = matchText.split("vs");
                    if (vsSplit.length != 2) continue;

                    String homeRaw = vsSplit[0];
                    String awayRaw = vsSplit[1];

                    String homeTeam = homeRaw.replaceAll("[0-9]", "").trim();
                    String awayTeam = awayRaw.replaceAll("[0-9]", "").trim();

                    String homeScoreStr = homeRaw.replaceAll("[^0-9]", "");
                    String awayScoreStr = awayRaw.replaceAll("[^0-9]", "");

                    Integer homeScore = homeScoreStr.isEmpty() ? null : Integer.parseInt(homeScoreStr);
                    Integer awayScore = awayScoreStr.isEmpty() ? null : Integer.parseInt(awayScoreStr);

                    String[] dateParts = currentDate.split("\\.");
                    LocalDate date = LocalDate.of(2026, Integer.parseInt(dateParts[0]), Integer.parseInt(dateParts[1]));

                    String status;
                    if (date.isBefore(LocalDate.now())) {
                        status = "종료";
                    } else if (date.isEqual(LocalDate.now())) {
                        // 일정 페이지에서 이미 스코어가 있으면 종료
                        if (homeScore != null && awayScore != null) {
                            status = "종료";
                        } else {
                            status = "예정";
                        }
                    } else {
                        status = "예정";
                    }

// 오늘 경기면 게임센터 스코어 적용
                    if (date.isEqual(LocalDate.now())) {
                        for (String key : todayScores.keySet()) {
                            if (stadium.contains(key)) {
                                int[] scores = todayScores.get(key);
                                homeScore = scores[0];
                                awayScore = scores[1];
                                status = "진행중";
                                break;
                            }
                        }
                    }

                    Game game = new Game();
                    game.setDate(date);
                    game.setHomeTeam(homeTeam);
                    game.setAwayTeam(awayTeam);
                    game.setHomeScore(homeScore);
                    game.setAwayScore(awayScore);
                    game.setStadium(stadium);
                    game.setStatus(status);

                    gameRepository.save(game);
                    System.out.println("저장: " + date + " " + homeTeam + " vs " + awayTeam + " " + homeScore + ":" + awayScore + " " + stadium + " [" + status + "]");
                }

                System.out.println("크롤링 및 저장 완료!");

            }} catch(Exception e){
                e.printStackTrace();
            } finally{
                driver.quit();
            }
        }


}