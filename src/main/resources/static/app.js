const lessons = [
    {
        id: "connect",
        title: "Connect",
        story: "Redis is an in-memory data structure server. Spring Boot talks to it through StringRedisTemplate, and Lettuce is the driver underneath.",
        tryThis: "Start Redis with docker compose up -d, then press PING.",
        actions: [
            { label: "PING", method: "GET", path: () => "/api/health", fields: [] }
        ]
    },
    {
        id: "strings",
        title: "Strings",
        story: "One key, one value. Counters are strings too. INCR is atomic, so two app instances cannot lose an update.",
        tryThis: "SET a greeting, GET it, then INCR the page-view counter twice. Open the counter key on the right and check that TYPE is string.",
        actions: [
            {
                label: "SET",
                method: "POST",
                path: () => "/api/strings/values",
                body: (f) => ({ key: f.key, value: f.value }),
                fields: [
                    { name: "key", label: "Key", value: "greeting" },
                    { name: "value", label: "Value", value: "hello" }
                ]
            },
            {
                label: "GET",
                method: "GET",
                path: (f) => "/api/strings/values/" + encodeURIComponent(f.key),
                fields: [{ name: "key", label: "Key", value: "greeting" }]
            },
            {
                label: "SET NX",
                method: "POST",
                path: () => "/api/strings/values/if-absent",
                body: (f) => ({ key: f.key, value: f.value }),
                fields: [
                    { name: "key", label: "Key", value: "greeting" },
                    { name: "value", label: "Value", value: "replaced?" }
                ]
            },
            {
                label: "INCR",
                method: "POST",
                path: (f) => "/api/strings/counters/" + encodeURIComponent(f.name) + "/incr",
                fields: [{ name: "name", label: "Counter", value: "page-views" }]
            }
        ]
    },
    {
        id: "hashes",
        title: "Hashes",
        story: "A hash is an object: several fields under one key. Update the city without rewriting the whole profile.",
        tryThis: "Save Ada, then change only the city, then load the profile again.",
        actions: [
            {
                label: "HSET profile",
                method: "PUT",
                path: (f) => "/api/hashes/" + encodeURIComponent(f.id),
                body: (f) => ({ name: f.name, email: f.email, city: f.city }),
                fields: [
                    { name: "id", label: "Id", value: "ada" },
                    { name: "name", label: "Name", value: "Ada Lovelace" },
                    { name: "email", label: "Email", value: "ada@example.com" },
                    { name: "city", label: "City", value: "London" }
                ]
            },
            {
                label: "HSET one field",
                method: "PUT",
                path: (f) => "/api/hashes/" + encodeURIComponent(f.id) + "/fields/" + encodeURIComponent(f.field),
                body: (f) => ({ value: f.value }),
                fields: [
                    { name: "id", label: "Id", value: "ada" },
                    { name: "field", label: "Field", value: "city" },
                    { name: "value", label: "Value", value: "Pune" }
                ]
            },
            {
                label: "HGETALL",
                method: "GET",
                path: (f) => "/api/hashes/" + encodeURIComponent(f.id),
                fields: [{ name: "id", label: "Id", value: "ada" }]
            }
        ]
    },
    {
        id: "lists",
        title: "Lists",
        story: "A list is ordered. LPUSH plus LTRIM is a short activity feed. LPUSH plus RPOP is a queue.",
        tryThis: "Push more than 20 activities and read them back. Then enqueue two jobs and pop them. The first job you added comes out first.",
        actions: [
            {
                label: "LPUSH activity",
                method: "POST",
                path: (f) => "/api/lists/activity/" + encodeURIComponent(f.user),
                body: (f) => ({ event: f.event }),
                fields: [
                    { name: "user", label: "User", value: "ada" },
                    { name: "event", label: "Event", value: "logged in" }
                ]
            },
            {
                label: "LRANGE activity",
                method: "GET",
                path: (f) => "/api/lists/activity/" + encodeURIComponent(f.user),
                fields: [{ name: "user", label: "User", value: "ada" }]
            },
            {
                label: "LPUSH job",
                method: "POST",
                path: () => "/api/lists/queue",
                body: (f) => ({ job: f.job }),
                fields: [{ name: "job", label: "Job", value: "send-welcome-email" }]
            },
            {
                label: "RPOP job",
                method: "POST",
                path: () => "/api/lists/queue/pop",
                fields: []
            }
        ]
    },
    {
        id: "sets",
        title: "Sets",
        story: "A set keeps each member once, with no order. SINTER runs in Redis, so both sets do not have to come back to Java.",
        tryThis: "Tag coffee with redis, tag coffee with java, tag tea with java, then intersect coffee and tea.",
        actions: [
            {
                label: "SADD",
                method: "POST",
                path: (f) => "/api/sets/items/" + encodeURIComponent(f.item),
                body: (f) => ({ tag: f.tag }),
                fields: [
                    { name: "item", label: "Item", value: "coffee" },
                    { name: "tag", label: "Tag", value: "redis" }
                ]
            },
            {
                label: "SMEMBERS",
                method: "GET",
                path: (f) => "/api/sets/items/" + encodeURIComponent(f.item),
                fields: [{ name: "item", label: "Item", value: "coffee" }]
            },
            {
                label: "SINTER",
                method: "GET",
                path: (f) => "/api/sets/intersect?left=" + encodeURIComponent(f.left) + "&right=" + encodeURIComponent(f.right),
                fields: [
                    { name: "left", label: "Left item", value: "coffee" },
                    { name: "right", label: "Right item", value: "tea" }
                ]
            }
        ]
    },
    {
        id: "zsets",
        title: "Sorted sets",
        story: "A sorted set gives every member a score and keeps them ordered. Leaderboards are the usual example.",
        tryThis: "Give Ada 50 points twice. That adds. Then set her score to 10. That replaces. Load the top of the board.",
        actions: [
            {
                label: "ZINCRBY",
                method: "POST",
                path: (f) => "/api/leaderboard/" + encodeURIComponent(f.player) + "/increment",
                body: (f) => ({ points: Number(f.points) }),
                fields: [
                    { name: "player", label: "Player", value: "ada" },
                    { name: "points", label: "Points", value: "50" }
                ]
            },
            {
                label: "ZADD",
                method: "PUT",
                path: (f) => "/api/leaderboard/" + encodeURIComponent(f.player),
                body: (f) => ({ score: Number(f.score) }),
                fields: [
                    { name: "player", label: "Player", value: "ada" },
                    { name: "score", label: "Score", value: "10" }
                ]
            },
            {
                label: "Top 10",
                method: "GET",
                path: () => "/api/leaderboard/top?limit=10",
                fields: []
            },
            {
                label: "One player",
                method: "GET",
                path: (f) => "/api/leaderboard/players/" + encodeURIComponent(f.player),
                fields: [{ name: "player", label: "Player", value: "ada" }]
            }
        ]
    },
    {
        id: "ttl",
        title: "Expiration",
        story: "Redis can delete a key for you. A login session is the classic case: write it with a countdown, and do not run a cleanup job.",
        tryThis: "Open a session with a 10 second TTL, then read it until ttlSeconds is -2.",
        actions: [
            {
                label: "SET EX",
                method: "POST",
                path: (f) => "/api/sessions/" + encodeURIComponent(f.user),
                body: (f) => ({ ttlSeconds: Number(f.ttlSeconds) }),
                fields: [
                    { name: "user", label: "User", value: "ada" },
                    { name: "ttlSeconds", label: "TTL seconds", value: "15" }
                ]
            },
            {
                label: "GET and TTL",
                method: "GET",
                path: (f) => "/api/sessions/" + encodeURIComponent(f.user),
                fields: [{ name: "user", label: "User", value: "ada" }]
            }
        ]
    },
    {
        id: "cache",
        title: "Cache",
        story: "The product catalog sleeps for 700ms to pretend it is a database. Redis answers the second read in a few milliseconds.",
        tryThis: "Load p1 with Spring Cache twice and compare the time. Evict, then load again. p1, p2, and p3 exist.",
        actions: [
            {
                label: "Spring @Cacheable",
                method: "GET",
                path: (f) => "/api/cache/spring/" + encodeURIComponent(f.id),
                fields: [{ name: "id", label: "Product", value: "p1" }]
            },
            {
                label: "Manual GET / SET",
                method: "GET",
                path: (f) => "/api/cache/manual/" + encodeURIComponent(f.id),
                fields: [{ name: "id", label: "Product", value: "p1" }]
            },
            {
                label: "Evict",
                method: "DELETE",
                path: (f) => "/api/cache/" + encodeURIComponent(f.id),
                fields: [{ name: "id", label: "Product", value: "p1" }]
            }
        ]
    },
    {
        id: "pubsub",
        title: "Pub/Sub",
        story: "PUBLISH reaches whoever is listening right now. It does not keep the message. The history list is a second write so you can still read it later.",
        tryThis: "Publish hello, then open the live inbox and the history. In another terminal: docker exec -it redis-lab redis-cli and SUBSCRIBE chat:lobby",
        actions: [
            {
                label: "PUBLISH",
                method: "POST",
                path: () => "/api/pubsub/messages",
                body: (f) => ({ channel: f.channel, message: f.message }),
                fields: [
                    { name: "channel", label: "Channel", value: "lobby" },
                    { name: "message", label: "Message", value: "hello redis" }
                ]
            },
            {
                label: "Live inbox",
                method: "GET",
                path: () => "/api/pubsub/live",
                fields: []
            },
            {
                label: "History list",
                method: "GET",
                path: (f) => "/api/pubsub/" + encodeURIComponent(f.channel) + "/history",
                fields: [{ name: "channel", label: "Channel", value: "lobby" }]
            }
        ]
    },
    {
        id: "ratelimit",
        title: "Rate limit",
        story: "INCR and EXPIRE make a fixed window. The limit is 5 calls per 10 seconds for your address, shared by every instance of the app.",
        tryThis: "Call once, then call 6 times. The sixth response is HTTP 429. Wait for the window and try again.",
        actions: [
            { label: "Call once", method: "GET", path: () => "/api/ratelimit/hello", fields: [] },
            { label: "Call 6 times", method: "GET", path: () => "/api/ratelimit/hello", fields: [], times: 6 }
        ]
    }
];

const lessonNav = document.querySelector("#lessons");
const workspace = document.querySelector("#workspace");
const keyList = document.querySelector("#key-list");
const health = document.querySelector("#health");
const banner = document.querySelector("#banner");

let currentId = "connect";

function fieldValues(form) {
    return Object.fromEntries(new FormData(form).entries());
}

async function request(method, path, body) {
    const response = await fetch(path, {
        method,
        headers: body ? { "Content-Type": "application/json" } : undefined,
        body: body ? JSON.stringify(body) : undefined
    });
    let data = {};
    try {
        data = await response.json();
    } catch {
        data = { error: response.statusText };
    }
    return { ok: response.ok, status: response.status, data };
}

function renderOutcome(outcome, note) {
    let box = workspace.querySelector(".outcome");
    if (!box) {
        box = document.createElement("div");
        box.className = "outcome";
        workspace.append(box);
    }
    box.replaceChildren();

    const status = document.createElement("p");
    status.className = "status " + (outcome.ok ? "ok" : "bad");
    status.textContent = "HTTP " + outcome.status + (note ? " · " + note : "");
    box.append(status);

    const data = outcome.data || {};
    if (data.whyThisMatters) {
        const why = document.createElement("p");
        why.textContent = data.whyThisMatters;
        box.append(why);
    }
    if (data.error) {
        const error = document.createElement("p");
        error.className = "status bad";
        error.textContent = data.error;
        box.append(error);
    }
    const result = data.result;
    if (result && typeof result === "object" && result.tookMillis != null) {
        const timing = document.createElement("p");
        timing.className = "timing";
        timing.textContent = result.tookMillis + " ms · " + result.servedFrom;
        box.append(timing);
    }
    if (Array.isArray(data.redisCommands) && data.redisCommands.length) {
        const heading = document.createElement("h3");
        heading.textContent = "Commands";
        const commands = document.createElement("div");
        commands.className = "commands";
        for (const command of data.redisCommands) {
            const code = document.createElement("code");
            code.textContent = command;
            commands.append(code);
        }
        box.append(heading, commands);
    }
    if ("result" in data) {
        const heading = document.createElement("h3");
        heading.textContent = "Result";
        const pre = document.createElement("pre");
        pre.textContent = JSON.stringify(data.result, null, 2);
        box.append(heading, pre);
    }
}

async function runAction(action, form, button) {
    const fields = form ? fieldValues(form) : {};
    const times = action.times || 1;
    button.disabled = true;
    const original = button.textContent;
    try {
        let outcome;
        for (let attempt = 1; attempt <= times; attempt++) {
            button.textContent = times > 1 ? "Call " + attempt + " of " + times : "Running…";
            outcome = await request(action.method, action.path(fields), action.body ? action.body(fields) : undefined);
            const note = !outcome.ok && times > 1 ? "stopped on call " + attempt : "";
            renderOutcome(outcome, note);
            if (!outcome.ok) {
                break;
            }
        }
        await loadKeys();
    } catch {
        renderOutcome({ ok: false, status: 0, data: { error: "The browser could not reach the app." } });
    } finally {
        button.disabled = false;
        button.textContent = original;
    }
}

function renderLesson(lesson) {
    currentId = lesson.id;
    document.title = lesson.title + " · Redis Lab";
    for (const button of lessonNav.querySelectorAll("button")) {
        button.classList.toggle("active", button.dataset.id === lesson.id);
    }
    workspace.replaceChildren();

    const title = document.createElement("h2");
    title.textContent = lesson.title;
    const story = document.createElement("p");
    story.className = "story";
    story.textContent = lesson.story;
    const tryThis = document.createElement("p");
    tryThis.className = "try";
    tryThis.textContent = lesson.tryThis;
    workspace.append(title, story, tryThis);

    for (const action of lesson.actions) {
        const card = document.createElement("form");
        card.className = "action";
        const heading = document.createElement("h3");
        heading.textContent = action.label;
        card.append(heading);
        if (action.fields.length) {
            const fields = document.createElement("div");
            fields.className = "fields";
            for (const field of action.fields) {
                const label = document.createElement("label");
                label.textContent = field.label;
                const input = document.createElement("input");
                input.name = field.name;
                input.value = field.value || "";
                input.required = true;
                label.append(input);
                fields.append(label);
            }
            card.append(fields);
        }
        const button = document.createElement("button");
        button.type = "submit";
        button.className = "primary";
        button.textContent = action.label;
        card.append(button);
        card.addEventListener("submit", (event) => {
            event.preventDefault();
            runAction(action, card, button);
        });
        workspace.append(card);
    }
}

function renderLessons() {
    lessonNav.replaceChildren();
    for (const lesson of lessons) {
        const button = document.createElement("button");
        button.type = "button";
        button.dataset.id = lesson.id;
        button.textContent = lesson.title;
        button.addEventListener("click", () => renderLesson(lesson));
        lessonNav.append(button);
    }
    renderLesson(lessons[0]);
}

function renderKeys(keys) {
    keyList.replaceChildren();
    if (!keys.length) {
        const empty = document.createElement("li");
        empty.className = "empty";
        empty.textContent = "No lab keys yet.";
        keyList.append(empty);
        return;
    }
    for (const key of keys) {
        const item = document.createElement("li");
        const button = document.createElement("button");
        button.type = "button";
        button.textContent = key;
        button.addEventListener("click", () => inspectKey(key));
        item.append(button);
        keyList.append(item);
    }
}

async function loadKeys() {
    try {
        const outcome = await request("GET", "/api/keys");
        if (outcome.ok) {
            renderKeys(outcome.data.result || []);
        }
    } catch {
        /* The health line reports a down server. */
    }
}

async function inspectKey(key) {
    const outcome = await request("GET", "/api/keys/inspect?key=" + encodeURIComponent(key));
    renderOutcome(outcome);
}

async function checkHealth() {
    try {
        const outcome = await request("GET", "/api/health");
        if (outcome.ok && outcome.data.result === "PONG") {
            health.textContent = "Redis PONG";
            health.className = "health ok";
            banner.hidden = true;
        } else {
            health.textContent = "Redis unavailable";
            health.className = "health bad";
            banner.hidden = false;
            banner.textContent = (outcome.data && outcome.data.error) || "Redis did not answer PING.";
        }
    } catch {
        health.textContent = "App not reachable";
        health.className = "health bad";
        banner.hidden = false;
        banner.textContent = "This page cannot reach Spring Boot. Start it with: mvn spring-boot:run";
    }
}

document.querySelector("#refresh-keys").addEventListener("click", loadKeys);
document.querySelector("#flush").addEventListener("click", async () => {
    if (!confirm("Delete lab: and products:: keys? Other Redis data stays.")) {
        return;
    }
    const outcome = await request("POST", "/api/keys/flush");
    renderOutcome(outcome);
    await loadKeys();
});

renderLessons();
loadKeys();
checkHealth();
setInterval(checkHealth, 8000);
