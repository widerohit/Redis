# Redis Lab

A Spring Boot app for learning Redis by running it. Every button calls a controller, the controller runs a Redis command through `StringRedisTemplate`, and the page shows that command next to the result.

You already know Spring Boot. The new piece is which Redis structure fits which problem.

## Run it

You need JDK 17 or newer, Maven, and Docker.

```powershell
docker compose up -d
mvn spring-boot:run
```

Open http://localhost:8080

Redis listens on `localhost:6379`. The container is named `redis-lab` and appends every write to disk (AOF), so keys survive a container restart. Stop it with `docker compose stop`.

Same commands from a shell, while the app is up:

```powershell
docker exec -it redis-lab redis-cli
```

```text
PING
GET lab:str:greeting
HGETALL lab:profile:ada
ZREVRANGE lab:board 0 9 WITHSCORES
TTL lab:session:ada
SUBSCRIBE chat:lobby
```

`SUBSCRIBE` blocks that terminal. Use another one to click Publish in the lab. Leave it with `Ctrl+C`.

## What to click, in order

| Lesson | Redis commands | The idea |
| --- | --- | --- |
| Connect | `PING` | The server is up. Lettuce is the driver. Your code uses `StringRedisTemplate`. |
| Strings | `SET`, `GET`, `SET NX`, `INCR` | One value per key. Counters are strings. `INCR` is atomic. |
| Hashes | `HSET`, `HGETALL` | An object made of fields. Change one field without rewriting the rest. |
| Lists | `LPUSH`, `LTRIM`, `LRANGE`, `RPOP` | Ordered. A feed trims to the newest items. A queue pushes on the left and pops on the right. |
| Sets | `SADD`, `SMEMBERS`, `SINTER` | Unique members, no order. Intersection happens inside Redis. |
| Sorted sets | `ZINCRBY`, `ZADD`, `ZREVRANGE`, `ZSCORE` | Unique members with a score. This is a leaderboard. |
| Expiration | `SET EX`, `TTL` | Redis deletes the key when the timer ends. `-2` means it is gone. |
| Cache | `GET`, `SET EX` | Cache-aside, once by hand and once with `@Cacheable`. The fake database sleeps 700ms. |
| Pub/Sub | `PUBLISH`, `PSUBSCRIBE` | Live delivery only. The history list is a separate write. |
| Rate limit | `INCR`, `EXPIRE` | Five calls per 10 seconds. The sixth is HTTP 429. |

The key list on the right uses `SCAN`, `TYPE`, and `TTL`. `SCAN` walks keys in pages. `KEYS` looks similar and blocks the server, so this lab does not call it. Clear lab keys deletes only `lab:*` and `products::*`. It does not run `FLUSHDB`.

## Where the code lives

```text
src/main/java/com/learn/redis
  config          Redis cache TTL and the Pub/Sub listener
  strings         SET, GET, INCR
  hashes          profiles
  lists           activity feed and job queue
  sets            tags
  zsets           leaderboard
  ttl             sessions
  cache           manual cache and @Cacheable
  pubsub          publish plus ChatListener
  ratelimit       fixed window
  keys            SCAN / TYPE / TTL
```

`StringRedisTemplate` is the one to read. It stores strings, so `redis-cli` shows the same values you wrote. Spring Cache is the exception: `@Cacheable` writes JSON under `products::<id>` for 30 seconds (`RedisConfig`).

A Redis key holds one type. After `INCR`, `TYPE` is still `string`. A hash, list, set, and sorted set are different types, and you cannot `GET` them.

## Try this after the buttons

1. Increment `page-views` from two browser tabs. Neither update is lost.
2. Push 25 activities. Only 20 remain (`LTRIM`).
3. Add the tag `redis` to `coffee` twice. The set still has one `redis`.
4. Publish a chat line with `SUBSCRIBE chat:lobby` open. `receivers` goes up. Quit redis-cli and the live message is gone; the history list is not.
5. Hit the rate limit, then inspect `lab:ratelimit:…` and watch `TTL` count down.

## What this lab leaves for later

Streams (`XADD`, consumer groups) when a queue must remember messages and who has read them. `MULTI`/`EXEC` when several commands must succeed or fail together. Lua when the check and the write must be one atomic script. Replication and persistence when you care what happens if the process dies. AOF is already on in `docker-compose.yml`; Redis can also snapshot with RDB.

## Tests

`mvn test` checks key-name rules and does not need Redis. The lessons themselves need the server from Docker.
