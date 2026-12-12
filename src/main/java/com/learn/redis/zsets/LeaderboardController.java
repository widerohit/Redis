package com.learn.redis.zsets;

import com.learn.redis.support.LessonResponse;
import com.learn.redis.support.Names;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/leaderboard")
public class LeaderboardController {

    private static final String BOARD = "lab:board";

    private final StringRedisTemplate redis;

    public LeaderboardController(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public record PointsRequest(Double points) {
    }

    public record ScoreRequest(Double score) {
    }

    public record Row(String player, double score) {
    }

    public record Standing(boolean ranked, String player, Double score, Long place) {
    }

    @PostMapping("/{player}/increment")
    public LessonResponse<Double> increment(@PathVariable String player, @RequestBody PointsRequest request) {
        String name = Names.safe(player);
        double points = points(request == null ? null : request.points());
        Double score = redis.opsForZSet().incrementScore(BOARD, name, points);
        return new LessonResponse<>(
                "sorted-sets",
                "A sorted set is a set whose members have a score. ZINCRBY adds points to the current score, like a game awarding points. Equal scores are fine. Members stay unique: Ada cannot appear twice.",
                List.of("ZINCRBY " + BOARD + " " + format(points) + " " + name),
                score
        );
    }

    @PutMapping("/{player}")
    public LessonResponse<Double> replace(@PathVariable String player, @RequestBody ScoreRequest request) {
        String name = Names.safe(player);
        if (request == null || request.score() == null || request.score().isNaN() || request.score() < 0 || request.score() > 1_000_000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Score must be between 0 and 1000000.");
        }
        redis.opsForZSet().add(BOARD, name, request.score());
        return new LessonResponse<>(
                "sorted-sets",
                "ZADD sets the score. If the player is already on the board, the score is replaced rather than added. Use ZINCRBY when you mean 'give more points'.",
                List.of("ZADD " + BOARD + " " + format(request.score()) + " " + name),
                request.score()
        );
    }

    @GetMapping("/top")
    public LessonResponse<List<Row>> top(@RequestParam(defaultValue = "10") int limit) {
        int size = Math.max(1, Math.min(limit, 20));
        Set<ZSetOperations.TypedTuple<String>> rows = redis.opsForZSet().reverseRangeWithScores(BOARD, 0, size - 1L);
        List<Row> ranking = new ArrayList<>();
        if (rows != null) {
            for (ZSetOperations.TypedTuple<String> row : rows) {
                if (row.getValue() != null && row.getScore() != null) {
                    ranking.add(new Row(row.getValue(), row.getScore()));
                }
            }
        }
        return new LessonResponse<>(
                "sorted-sets",
                "ZREVRANGE reads highest score first. Ask for the top 10 and Redis does the ordering. You do not sort in Java. Rank is by score, and this range is 0-based: 0 is first place.",
                List.of("ZREVRANGE " + BOARD + " 0 " + (size - 1) + " WITHSCORES"),
                ranking
        );
    }

    @GetMapping("/players/{player}")
    public LessonResponse<Standing> one(@PathVariable String player) {
        String name = Names.safe(player);
        Double score = redis.opsForZSet().score(BOARD, name);
        Long index = redis.opsForZSet().reverseRank(BOARD, name);
        Long place = index == null ? null : index + 1;
        return new LessonResponse<>(
                "sorted-sets",
                "ZREVRANK is the player's place from the top, starting at 0. This response adds 1 so the UI can say 1st, 2nd, 3rd. ZSCORE reads that player's score without loading the whole board.",
                List.of("ZREVRANK " + BOARD + " " + name, "ZSCORE " + BOARD + " " + name),
                new Standing(index != null, name, score, place)
        );
    }

    private static double points(Double points) {
        double value = points == null ? 10d : points;
        if (value < -1000 || value > 1000 || Double.isNaN(value)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Points must be between -1000 and 1000.");
        }
        return value;
    }

    private static String format(double value) {
        if (value == Math.rint(value)) {
            return Long.toString((long) value);
        }
        return Double.toString(value);
    }
}
