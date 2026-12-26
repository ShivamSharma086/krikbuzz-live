const matchId = "demo";

const recentBalls = [];

let lastSeq = 0;
let predictionTarget = null;
let predictionBusy = false;
let submittedTarget = null;

const displayedChatIds = new Set();

let chatSending = false;


// 1. Live Scoreboard

async function loadScoreboard() {

    try {

        const response = await fetch(
            `/api/matches/${matchId}`
        );

        if (!response.ok) {
            throw new Error("Unable to load match");
        }

        const match = await response.json();

        document.getElementById("team1").textContent =
            match.team1;

        document.getElementById("team2").textContent =
            match.team2;

        document.getElementById("score").textContent =
            `${match.totalRuns}/${match.wickets}`;

        const overs = Math.floor(match.legalBalls / 6);

        const balls = match.legalBalls % 6;

        document.getElementById("overs").textContent =
            `${overs}.${balls} Overs`;

        document.getElementById("runs").textContent =
            match.totalRuns;

        document.getElementById("wickets").textContent =
            match.wickets;

        document.getElementById("balls").textContent =
            match.legalBalls;

        const runRate = match.legalBalls > 0
            ? (match.totalRuns * 6 / match.legalBalls).toFixed(2)
            : "0.00";

        document.getElementById("runRate").textContent =
            runRate;

        updatePredictionTarget(match);

    } catch (error) {

        console.error("Scoreboard error:", error);
    }
}


// 2. WebSocket Connection

function connectWebSocket() {

    const protocol =
        location.protocol === "https:" ? "wss:" : "ws:";

    const socket = new WebSocket(
        `${protocol}//${location.host}/ws?matchId=${matchId}&since=${lastSeq}`
    );

    const status = document.getElementById("status");

    socket.onopen = function () {

        status.textContent = "● Connected - Live";

        status.classList.add("connected");

        loadScoreboard();
        loadLeaderboard();
        loadChatHistory();
    };

    socket.onmessage = function (event) {

        try {

            const data = JSON.parse(event.data);

            if (data.type === "chat") {

                displayChatMessage(data.message);

                return;
            }

            if (data.type === "commentary") {

                if (data.matchId === matchId) {

                    updateAiCommentary(
                        data.seq,
                        data.commentary
                    );
                }

                return;
            }

            if (data.type !== "ball") {
                return;
            }

            if (data.ball.matchId !== matchId) {
                return;
            }

            if (data.seq <= lastSeq) {
                return;
            }

            lastSeq = data.seq;

            const ball = data.ball;

            addRecentBall(ball);

            addCommentary(ball);

            loadScoreboard();

            loadLeaderboard();

        } catch (error) {

            console.error("WebSocket message error:", error);
        }
    };

    socket.onclose = function () {

        status.textContent = "Reconnecting...";

        status.classList.remove("connected");

        setTimeout(connectWebSocket, 3000);
    };

    socket.onerror = function () {

        status.textContent = "Connection error";
    };
}


// 3. Recent Deliveries

function addRecentBall(ball) {

    const value = ball.wicket
        ? "W"
        : ball.totalRuns;

    recentBalls.push(value);

    if (recentBalls.length > 6) {

        recentBalls.shift();
    }

    const container =
        document.getElementById("recentBalls");

    container.replaceChildren();

    recentBalls.forEach(value => {

        const element = document.createElement("div");

        element.className = "ball";

        if (value === "W") {

            element.classList.add("wicket");

        } else if (value === 4) {

            element.classList.add("four");

        } else if (value === 6) {

            element.classList.add("six");
        }

        element.textContent = value;

        container.appendChild(element);
    });
}


// 4. Live Commentary

function addCommentary(ball) {

    const feed = document.getElementById("feed");

    if (feed.childElementCount === 0) {

        feed.textContent = "";
    }

    let message;

    if (ball.wicket) {

        message = "WICKET! A batter is dismissed.";

    } else if (ball.totalRuns === 6) {

        message = "SIX! Six runs added.";

    } else if (ball.totalRuns === 4) {

        message = "FOUR! Four runs added.";

    } else if (ball.totalRuns === 0) {

        message = "Dot ball. No runs scored.";

    } else {

        message = `${ball.totalRuns} run(s) added.`;
    }

    const item = document.createElement("div");

    item.className = "commentary";

    item.id = `commentary-${ball.seq}`;

    const over = document.createElement("strong");

    over.textContent =
        `${ball.overNumber}.${ball.ballNumber}`;

    const text = document.createElement("p");

    text.textContent = message;

    item.appendChild(over);

    item.appendChild(text);

    feed.prepend(item);

    if (feed.children.length > 30) {

        feed.lastElementChild.remove();
    }
}


// 5. Update AI Commentary

function updateAiCommentary(seq, commentary) {

    const item = document.getElementById(
        `commentary-${seq}`
    );

    if (!item) {
        return;
    }

    const text = item.querySelector("p");

    if (text) {

        text.textContent = commentary;
    }

    item.classList.add("ai-generated");

    if (!item.querySelector(".ai-label")) {

        const label = document.createElement("span");

        label.className = "ai-label";

        label.textContent = "✦ AI Commentary";

        item.appendChild(label);
    }
}


// 6. Login Verification

async function checkLogin() {

    const token = sessionStorage.getItem("token");

    const authActions =
        document.getElementById("authActions");

    if (!token || !authActions) {

        updatePredictionButtons();

        return;
    }

    try {

        const response = await fetch("/api/auth/me", {

            headers: {

                "Authorization": `Bearer ${token}`
            }
        });

        if (response.status === 401 ||
            response.status === 403) {

            sessionStorage.removeItem("token");

            sessionStorage.removeItem("user");

            updatePredictionButtons();

            return;
        }

        if (!response.ok) {

            return;
        }

        const profile = await response.json();

        const user = JSON.parse(
            sessionStorage.getItem("user") || "{}"
        );

        authActions.replaceChildren();

        const name = document.createElement("span");

        name.className = "user-name";

        name.textContent =
            "👤 " + (user.name || profile.email);

        const logoutButton =
            document.createElement("button");

        logoutButton.className = "logout-btn";

        logoutButton.textContent = "Logout";

        logoutButton.addEventListener("click", logout);

        authActions.appendChild(name);

        authActions.appendChild(logoutButton);

        updatePredictionButtons();

    } catch (error) {

        console.error("Login verification error:", error);
    }
}


// 7. Logout

function logout() {

    sessionStorage.removeItem("token");

    sessionStorage.removeItem("user");

    window.location.href = "/";
}


// 8. Prediction Buttons

function updatePredictionButtons() {

    const token = sessionStorage.getItem("token");

    const alreadySubmitted =
        predictionTarget &&
        submittedTarget === predictionTarget.key;

    document.querySelectorAll(".prediction-btn")
        .forEach(button => {

            button.disabled =
                !token ||
                !predictionTarget ||
                predictionBusy ||
                alreadySubmitted;
        });
}


// 9. Calculate Next Available Over

function updatePredictionTarget(match) {

    const predictionOver =
        document.getElementById("predictionOver");

    if (!predictionOver) {

        return;
    }

    const over = Math.ceil(match.legalBalls / 6);

    if (over >= 20 ||
        String(match.status).toUpperCase() !== "LIVE") {

        predictionTarget = null;

        predictionOver.textContent =
            "Waiting for the next available over...";

        updatePredictionButtons();

        return;
    }

    const key = `${match.currentInnings}-${over}`;

    if (predictionTarget?.key !== key) {

        showPredictionMessage("", "#94a3b8");
    }

    predictionTarget = {

        innings: match.currentInnings,

        over: over,

        key: key
    };

    predictionOver.textContent =
        `Innings ${match.currentInnings} | Over ${over + 1}`;

    if (!sessionStorage.getItem("token")) {

        showPredictionMessage(
            "Please login to submit a prediction.",
            "#facc15"
        );
    }

    updatePredictionButtons();
}


// 10. Submit Prediction

async function submitPrediction(bucket) {

    const token = sessionStorage.getItem("token");

    if (!token) {

        window.location.href = "/login.html";

        return;
    }

    if (!predictionTarget || predictionBusy) {

        return;
    }

    if (submittedTarget === predictionTarget.key) {

        showPredictionMessage(
            "You already predicted this over.",
            "#facc15"
        );

        return;
    }

    const target = { ...predictionTarget };

    predictionBusy = true;

    updatePredictionButtons();

    showPredictionMessage(
        "Submitting prediction...",
        "#94a3b8"
    );

    try {

        const response = await fetch(

            `/api/matches/${matchId}/predictions`,

            {

                method: "POST",

                headers: {

                    "Content-Type": "application/json",

                    "Authorization": `Bearer ${token}`
                },

                body: JSON.stringify({

                    innings: target.innings,

                    over: target.over,

                    bucket: bucket
                })
            }
        );

        if (response.status === 401) {

            sessionStorage.removeItem("token");

            sessionStorage.removeItem("user");

            window.location.href = "/login.html";

            return;
        }

        if (response.status === 403) {

            showPredictionMessage(
                "You are not authorized to predict.",
                "#ef4444"
            );

            return;
        }

        if (response.status === 409) {

            await loadScoreboard();

            showPredictionMessage(
                "Over locked or prediction already submitted.",
                "#facc15"
            );

            return;
        }

        if (!response.ok) {

            throw new Error("Prediction failed");
        }

        const result = await response.json();

        submittedTarget = target.key;

        showPredictionMessage(
            `Prediction saved! Over ${target.over + 1}: ${result.bucket} runs`,
            "#34d399"
        );

        loadLeaderboard();

    } catch (error) {

        console.error("Prediction error:", error);

        showPredictionMessage(
            "Unable to submit prediction. Try again.",
            "#ef4444"
        );

    } finally {

        predictionBusy = false;

        updatePredictionButtons();
    }
}


// 11. Prediction Status Message

function showPredictionMessage(message, color) {

    const element =
        document.getElementById("predictionMessage");

    if (!element) {

        return;
    }

    element.textContent = message;

    element.style.color = color;
}


// 12. Live Leaderboard

async function loadLeaderboard() {

    const tableBody =
        document.getElementById("leaderboardBody");

    if (!tableBody) {

        return;
    }

    try {

        const response = await fetch(
            `/api/matches/${matchId}/leaderboard`
        );

        if (!response.ok) {

            throw new Error("Unable to load leaderboard");
        }

        const players = await response.json();

        tableBody.replaceChildren();

        if (players.length === 0) {

            showLeaderboardMessage(
                "No completed predictions yet."
            );

            return;
        }

        players.forEach(player => {

            const row = document.createElement("tr");

            const rank = document.createElement("td");

            if (player.rank === 1) {

                rank.textContent = "🥇 1";

            } else if (player.rank === 2) {

                rank.textContent = "🥈 2";

            } else if (player.rank === 3) {

                rank.textContent = "🥉 3";

            } else {

                rank.textContent = player.rank;
            }

            const name = document.createElement("td");

            name.textContent = player.name;

            const points = document.createElement("td");

            points.textContent = player.points;

            row.appendChild(rank);

            row.appendChild(name);

            row.appendChild(points);

            tableBody.appendChild(row);
        });

    } catch (error) {

        console.error("Leaderboard error:", error);

        showLeaderboardMessage(
            "Unable to load leaderboard."
        );
    }
}


// 13. Leaderboard Message

function showLeaderboardMessage(message) {

    const tableBody =
        document.getElementById("leaderboardBody");

    if (!tableBody) {

        return;
    }

    tableBody.replaceChildren();

    const row = document.createElement("tr");

    const cell = document.createElement("td");

    cell.colSpan = 3;

    cell.textContent = message;

    row.appendChild(cell);

    tableBody.appendChild(row);
}


// 14. Load Chat History

async function loadChatHistory() {

    try {

        const response = await fetch(
            `/api/matches/${matchId}/chat`
        );

        if (!response.ok) {

            throw new Error("Unable to load chat");
        }

        const messages = await response.json();

        messages.forEach(message => {

            displayChatMessage(message);
        });

        const container =
            document.getElementById("chatMessages");

        if (displayedChatIds.size === 0) {

            container.textContent =
                "No messages yet. Start the conversation!";
        }

        container.scrollTop = container.scrollHeight;

    } catch (error) {

        console.error("Chat history error:", error);

        showChatStatus(
            "Unable to load chat history.",
            "#ef4444"
        );
    }
}


// 15. Display Chat Message

function displayChatMessage(message) {

    if (!message || message.matchId !== matchId) {

        return;
    }

    if (displayedChatIds.has(message.id)) {

        return;
    }

    const container =
        document.getElementById("chatMessages");

    if (!container) {

        return;
    }

    if (displayedChatIds.size === 0) {

        container.replaceChildren();
    }

    displayedChatIds.add(message.id);

    const item = document.createElement("div");

    item.className = "chat-message";

    item.dataset.messageId = message.id;

    const avatar = document.createElement("div");

    avatar.className = "chat-avatar";

    avatar.textContent =
        (message.senderName || "Fan")
            .charAt(0)
            .toUpperCase();

    const content = document.createElement("div");

    content.className = "chat-content";

    const userInfo = document.createElement("div");

    userInfo.className = "chat-user-info";

    const username = document.createElement("span");

    username.className = "chat-username";

    username.textContent = message.senderName || "Fan";

    const time = document.createElement("span");

    time.className = "chat-time";

    const date = new Date(message.createdAt);

    time.textContent = Number.isNaN(date.getTime())
        ? ""
        : date.toLocaleTimeString([], {
            hour: "2-digit",
            minute: "2-digit"
        });

    const text = document.createElement("div");

    text.className = "chat-text";

    text.textContent = message.text;

    userInfo.appendChild(username);

    userInfo.appendChild(time);

    content.appendChild(userInfo);

    content.appendChild(text);

    item.appendChild(avatar);

    item.appendChild(content);

    const nextMessage = Array.from(
        container.querySelectorAll(".chat-message")
    ).find(element =>
        Number(element.dataset.messageId) > Number(message.id)
    );

    container.insertBefore(item, nextMessage || null);

    while (container.children.length > 100) {

        const oldest = container.firstElementChild;

        displayedChatIds.delete(
            Number(oldest.dataset.messageId)
        );

        oldest.remove();
    }

    container.scrollTop = container.scrollHeight;
}


// 16. Send Chat Message With AI Moderation

async function sendChatMessage(event) {

    event.preventDefault();

    if (chatSending) {

        return;
    }

    const token = sessionStorage.getItem("token");

    if (!token) {

        showChatStatus(
            "Please login to send a message.",
            "#facc15"
        );

        return;
    }

    const input = document.getElementById("chatInput");

    const button = document.getElementById("chatSendBtn");

    const message = input.value.trim();

    if (!message) {

        return;
    }

    chatSending = true;

    button.disabled = true;

    button.textContent = "Checking...";

    showChatStatus(
        "AI is checking your message...",
        "#94a3b8"
    );

    try {

        const response = await fetch(

            `/api/matches/${matchId}/chat`,

            {

                method: "POST",

                headers: {

                    "Content-Type": "application/json",

                    "Authorization": `Bearer ${token}`
                },

                body: JSON.stringify({

                    text: message
                })
            }
        );

        if (response.status === 401) {

            sessionStorage.removeItem("token");

            sessionStorage.removeItem("user");

            window.location.href = "/login.html";

            return;
        }

        if (response.status === 403) {

            showChatStatus(
                "You are not authorized to send messages.",
                "#ef4444"
            );

            return;
        }

        if (response.status === 429) {

            showChatStatus(
                "Too many messages. Wait a few seconds.",
                "#facc15"
            );

            return;
        }

        if (response.status === 422) {

            showChatStatus(
                "Message blocked. Please be respectful.",
                "#ef4444"
            );

            return;
        }

        if (response.status === 503) {

            showChatStatus(
                "AI moderation is temporarily unavailable. Try again.",
                "#facc15"
            );

            return;
        }

        if (!response.ok) {

            throw new Error("Unable to send message");
        }

        const savedMessage = await response.json();

        displayChatMessage(savedMessage);

        if (input.value.trim() === message) {

            input.value = "";
        }

        showChatStatus("", "#34d399");

        input.focus();

    } catch (error) {

        console.error("Chat error:", error);

        showChatStatus(
            "Unable to send message. Try again.",
            "#ef4444"
        );

    } finally {

        chatSending = false;

        button.disabled = false;

        button.textContent = "Send ➤";
    }
}


// 17. Chat Status Message

function showChatStatus(message, color) {

    const status = document.getElementById("chatStatus");

    if (status) {

        status.textContent = message;

        status.style.color = color;
    }
}


// 18. Initialize Application

 document.addEventListener("DOMContentLoaded", function () {

     loadScoreboard();

     connectWebSocket();

     checkLogin();

     loadLeaderboard();

     const chatForm = document.getElementById("chatForm");

     if (chatForm) {

         chatForm.addEventListener(
             "submit",
             sendChatMessage
         );

         loadChatHistory();

         if (!sessionStorage.getItem("token")) {

             showChatStatus(
                 "Please login to join the conversation.",
                 "#facc15"
             );
         }
     }

     const askForm = document.getElementById("askForm");

     if (askForm) {

         askForm.addEventListener(
             "submit",
             askMatch
         );

         if (!sessionStorage.getItem("token")) {

             const askStatus = document.getElementById("askStatus");

             if (askStatus) {

                 askStatus.textContent =
                     "Please login to ask questions.";

                 askStatus.style.color = "#facc15";
             }
         }
     }
 });


// Ask the Match

let askBusy = false;

async function askMatch(event) {

    if (event) {
        event.preventDefault();
    }

    if (askBusy) {
        return;
    }

    const token = sessionStorage.getItem("token");

    const input = document.getElementById("askInput");

    const button = document.getElementById("askBtn");

    const status = document.getElementById("askStatus");

    const question = input.value.trim();

    if (!token) {

        status.textContent = "Please login to ask questions.";

        status.style.color = "#facc15";

        return;
    }

    if (!question || question.length > 500) {
        return;
    }

    addAskMessage(question, "ask-question");

    input.value = "";

    askBusy = true;

    button.disabled = true;

    button.textContent = "Thinking...";

    status.textContent = "AI is analysing match data...";

    status.style.color = "#94a3b8";

    try {

        const response = await fetch(
            `/api/matches/${matchId}/ask`,
            {
                method: "POST",

                headers: {
                    "Content-Type": "application/json",
                    "Authorization": `Bearer ${token}`
                },

                body: JSON.stringify({
                    question: question
                })
            }
        );

        if (response.status === 401) {

            sessionStorage.removeItem("token");

            sessionStorage.removeItem("user");

            window.location.href = "/login.html";

            return;
        }

        if (response.status === 503) {

            throw new Error(
                "AI assistant is temporarily unavailable."
            );
        }

        if (!response.ok) {

            throw new Error(
                "Unable to answer your question."
            );
        }

        const data = await response.json();

        addAskMessage(data.answer, "ask-answer");

        status.textContent = "";

    } catch (error) {

        console.error("Ask Match error:", error);

        status.textContent = error.message;

        status.style.color = "#ef4444";

    } finally {

        askBusy = false;

        button.disabled = false;

        button.textContent = "Ask ➤";

        input.focus();
    }
}


// Display questions and answers

function addAskMessage(message, className) {

    const container = document.getElementById("askMessages");

    const element = document.createElement("div");

    element.className = className;

    element.textContent = message;

    container.appendChild(element);

    while (container.children.length > 100) {

        container.firstElementChild.remove();
    }

    container.scrollTop = container.scrollHeight;
}


// Quick question buttons

function quickAsk(question) {

    if (askBusy) {
        return;
    }

    document.getElementById("askInput").value = question;

    askMatch();
}