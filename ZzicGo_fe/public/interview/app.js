(() => {
  const $ = (id) => document.getElementById(id);
  const categoryEl = $("category");
  const questionEl = $("question");
  const questionCard = $("question-card");
  const favoriteCurrent = $("favorite-current");
  const hiddenQuestionEl = $("hidden-question");
  const toggleQuestionButton = $("toggle-question");
  const filterEl = $("filter");
  const drawButton = $("draw");
  const replayButton = $("replay");
  const speechStatus = $("speech-status");
  const speechRate = $("speech-rate");
  const speechPitch = $("speech-pitch");
  const speechLowerEnding = $("speech-lower-ending");
  const speech = typeof window.SpeechSynthesisUtterance === "function" ? window.speechSynthesis : null;
  const AudioContext = window.AudioContext || window.webkitAudioContext;
  const useLocalSpeech = AudioContext && ["localhost", "127.0.0.1", "[::1]"].includes(location.hostname);
  const noRepeatEl = $("noRepeat");
  const statusEl = $("status");
  const stopwatchDisplay = $("stopwatch-display");
  const stopwatchToggle = $("stopwatch-toggle");
  const stopwatchReset = $("stopwatch-reset");
  const main = $("interview-main");
  const libraryPanel = $("question-library");
  const libraryToggle = $("library-toggle");
  const libraryClose = $("library-close");
  const libraryBackdrop = $("library-backdrop");
  const libraryStatus = $("library-status");
  const libraryList = $("question-list");
  const libraryItem = $("question-list-item");
  const favoritesOnly = $("favorites-only");
  const clearViewedButton = $("clear-viewed");
  const narrowScreen = window.matchMedia("(max-width: 760px)");
  let libraryOpen = false;

  let questions = [];
  let currentUtterance = null;
  let audioContext;
  let localRequest;
  let localSource;
  const activityScope = window.ZzicGoActivity?.scope() ?? "guest";
  const scopedKey = key => activityScope === "guest" ? key : `${key}:${activityScope}`;
  const viewedKey = scopedKey("interview.viewedQuestions");
  const favoritesKey = scopedKey("interview.favoriteQuestions");
  window.addEventListener("storage", event => {
    if ((event.key === "accessToken" || event.key === null)
        && window.ZzicGoActivity?.scope() !== activityScope) location.reload();
  });
  const viewed = readQuestionIds(viewedKey);
  const favorites = readQuestionIds(favoritesKey);
  const libraryRows = new Map();
  let selectedId = null;
  let questionHidden = false;
  let elapsedMs = 0;
  let startedAt = null;
  let stopwatchInterval = null;

  function readPreference(key) {
    try {
      return window.localStorage.getItem(key);
    } catch {
      return null;
    }
  }

  function savePreference(key, value) {
    if (activityScope === "unknown-session" || window.ZzicGoActivity?.scope() !== activityScope) return;
    try {
      window.localStorage.setItem(key, value);
    } catch {
      // Keep the setting for the current page.
    }
  }

  function readQuestionIds(key) {
    try {
      const ids = JSON.parse(readPreference(key));
      return new Set(Array.isArray(ids) ? ids.filter(id => typeof id === "string") : []);
    } catch {
      return new Set();
    }
  }

  function configureSpeechSlider(slider, key, format) {
    const output = $(`${slider.id}-value`);
    const saved = readPreference(key);
    if (saved !== null && Number.isFinite(Number(saved))) slider.value = saved;

    function render() {
      const label = format(slider.valueAsNumber);
      output.textContent = label;
      slider.setAttribute("aria-valuetext", label);
    }

    render();
    slider.addEventListener("input", render);
    slider.addEventListener("change", () => savePreference(key, slider.value));
  }

  configureSpeechSlider(speechRate, "interview.speechRate", value => `${value.toFixed(1)}배`);
  configureSpeechSlider(speechPitch, "interview.speechPitch", value => {
    if (value === 0) return "기본";
    return `${Math.abs(value)}반음 ${value < 0 ? "낮게" : "높게"}`;
  });
  speechLowerEnding.disabled = !useLocalSpeech;
  speechLowerEnding.checked = readPreference("interview.speechLowerEnding") === "true";
  speechLowerEnding.addEventListener("change", () => {
    savePreference("interview.speechLowerEnding", String(speechLowerEnding.checked));
  });

  function formatElapsed(milliseconds) {
    const totalSeconds = Math.floor(milliseconds / 1000);
    const seconds = totalSeconds % 60;
    const minutes = Math.floor(totalSeconds / 60) % 60;
    const hours = Math.floor(totalSeconds / 3600);
    const pad = (value) => String(value).padStart(2, "0");
    return hours > 0
      ? `${pad(hours)}:${pad(minutes)}:${pad(seconds)}`
      : `${pad(Math.floor(totalSeconds / 60))}:${pad(seconds)}`;
  }

  function renderStopwatch() {
    const currentElapsed = elapsedMs + (startedAt === null ? 0 : performance.now() - startedAt);
    const formatted = formatElapsed(currentElapsed);
    if (stopwatchDisplay.textContent !== formatted) stopwatchDisplay.textContent = formatted;
  }

  function toggleStopwatch() {
    if (startedAt !== null) {
      elapsedMs += performance.now() - startedAt;
      startedAt = null;
      window.clearInterval(stopwatchInterval);
      stopwatchInterval = null;
      stopwatchToggle.textContent = "시작";
      stopwatchToggle.setAttribute("aria-pressed", "false");
      renderStopwatch();
      return;
    }

    startedAt = performance.now();
    stopwatchInterval = window.setInterval(renderStopwatch, 200);
    stopwatchToggle.textContent = "정지";
    stopwatchToggle.setAttribute("aria-pressed", "true");
    renderStopwatch();
  }

  function resetStopwatch() {
    if (startedAt !== null) {
      window.clearInterval(stopwatchInterval);
      stopwatchInterval = null;
      startedAt = null;
      stopwatchToggle.textContent = "시작";
      stopwatchToggle.setAttribute("aria-pressed", "false");
    }
    elapsedMs = 0;
    renderStopwatch();
  }

  function currentPool() {
    const category = filterEl.value;
    return questions.filter((item) => !category || item.category === category);
  }

  function isUnread(item) {
    return !viewed.has(String(item.id));
  }

  function updateStatus() {
    const pool = currentPool();
    const remaining = pool.filter(isUnread).length;
    statusEl.textContent = `남은 질문 ${remaining} / ${pool.length}개`;
  }

  function stopReading() {
    currentUtterance = null;
    speech?.cancel();
    localRequest?.abort();
    localRequest = null;
    localSource?.stop();
    localSource = null;
    speechStatus.textContent = "";
  }

  async function readQuestion(text) {
    stopReading();
    const voiceSettings = {
      speed: speechRate.valueAsNumber,
      pitch: speechPitch.valueAsNumber,
      lowerEnding: speechLowerEnding.checked,
    };
    if (!useLocalSpeech) {
      readWithBrowser(text, voiceSettings);
      return;
    }

    const request = new AbortController();
    localRequest = request;
    const timeout = window.setTimeout(() => request.abort(), 10000);
    try {
      audioContext ??= new AudioContext();
      await audioContext.resume();
      const response = await fetch("/interview-local-tts", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ text, ...voiceSettings }),
        signal: request.signal,
      });
      if (!response.ok) throw new Error("Local speech synthesis failed");
      const buffer = await audioContext.decodeAudioData(await response.arrayBuffer());
      if (localRequest !== request) return;
      if (request.signal.aborted) throw new Error("Local speech synthesis timed out");

      const source = audioContext.createBufferSource();
      source.buffer = buffer;
      source.connect(audioContext.destination);
      source.onended = () => {
        source.disconnect();
        if (localSource === source) localSource = null;
      };
      source.start();
      localSource = source;
    } catch {
      if (localRequest !== request) return;
      readWithBrowser(text, voiceSettings, "로컬 음성에 연결할 수 없어 브라우저 음성으로 읽어요.");
    } finally {
      window.clearTimeout(timeout);
      if (localRequest === request) localRequest = null;
    }
  }

  function readWithBrowser(text, { speed, pitch }, notice = "") {
    if (!speech) {
      speechStatus.textContent = "이 브라우저에서는 음성 읽기를 사용할 수 없어요.";
      return;
    }

    speechStatus.textContent = notice;
    const utterance = new window.SpeechSynthesisUtterance(text);
    utterance.lang = "ko-KR";
    utterance.rate = speed;
    utterance.pitch = 2 ** (pitch / 12);
    const voice = speech.getVoices().find(({ lang }) => /^ko(?:-|_|$)/i.test(lang));
    if (voice) utterance.voice = voice;

    utterance.onend = () => {
      if (currentUtterance === utterance) currentUtterance = null;
    };
    utterance.onerror = ({ error }) => {
      if (currentUtterance !== utterance) return;
      currentUtterance = null;
      speechStatus.textContent = error === "language-unavailable" || error === "voice-unavailable"
        ? "한국어 음성을 사용할 수 없어요. 기기의 한국어 음성 설정을 확인해 주세요."
        : "질문을 읽지 못했어요. 다시 듣기를 눌러 주세요.";
    };
    currentUtterance = utterance;
    speech.speak(utterance);
  }

  function setLibraryOpen(open) {
    libraryOpen = open;
    libraryPanel.classList.toggle("is-open", open);
    libraryPanel.inert = !open;
    libraryToggle.setAttribute("aria-expanded", String(open));
    main.inert = open && narrowScreen.matches;
    (open ? libraryClose : libraryToggle).focus({ preventScroll: true });
  }

  function renderFavorite(button, isFavorite) {
    button.setAttribute("aria-pressed", String(isFavorite));
    button.firstElementChild.textContent = isFavorite ? "★" : "☆";
  }

  function toggleFavorite(id) {
    if (favorites.has(id)) favorites.delete(id);
    else favorites.add(id);
    savePreference(favoritesKey, JSON.stringify([...favorites]));
    renderLibrary();
  }

  function renderLibrary() {
    favoriteCurrent.disabled = selectedId === null;
    renderFavorite(favoriteCurrent, favorites.has(selectedId));
    clearViewedButton.disabled = viewed.size === 0;
    let visibleCount = 0;
    let unreadCount = 0;
    for (const [id, { row, select, favorite, meta, category }] of libraryRows) {
      const wasViewed = viewed.has(id);
      const isFavorite = favorites.has(id);
      row.hidden = favoritesOnly.checked && !isFavorite;
      if (!row.hidden) {
        visibleCount += 1;
        if (!wasViewed) unreadCount += 1;
      }
      row.toggleAttribute("data-viewed", wasViewed);
      meta.textContent = wasViewed ? `${category} · 열어봄` : category;
      if (selectedId === id) select.setAttribute("aria-current", "true");
      else select.removeAttribute("aria-current");
      renderFavorite(favorite, isFavorite);
    }
    libraryStatus.textContent = favoritesOnly.checked && visibleCount === 0
      ? "즐겨찾기한 질문이 없어요."
      : `남은 질문 ${unreadCount}개`;
  }

  function buildLibrary() {
    for (const item of questions) {
      const id = String(item.id);
      const row = libraryItem.content.firstElementChild.cloneNode(true);
      const select = row.querySelector(".question-select");
      const favorite = row.querySelector(".question-favorite");
      const meta = row.querySelector(".question-list-meta");
      row.querySelector(".question-list-text").textContent = item.question;
      favorite.setAttribute("aria-label", `즐겨찾기: ${item.question}`);
      select.addEventListener("click", () => {
        showQuestion(item);
        setLibraryOpen(false);
        questionCard.scrollIntoView({ block: "nearest" });
      });
      favorite.addEventListener("click", () => {
        toggleFavorite(id);
        if (row.hidden) favoritesOnly.focus();
      });
      libraryRows.set(id, { row, select, favorite, meta, category: item.category });
      libraryList.append(row);
    }
    favoritesOnly.disabled = false;
    renderLibrary();
  }

  function renderQuestionVisibility() {
    const hasQuestion = selectedId !== null;
    const hidden = hasQuestion && questionHidden;
    questionEl.hidden = hidden;
    hiddenQuestionEl.hidden = !hidden;
    toggleQuestionButton.disabled = !hasQuestion;
    toggleQuestionButton.textContent = hidden ? "질문 보기" : "질문 가리기";
    toggleQuestionButton.setAttribute("aria-expanded", String(hasQuestion && !hidden));
  }

  function draw() {
    let pool = currentPool();
    if (noRepeatEl.checked) pool = pool.filter(isUnread);
    if (pool.length === 0) {
      stopReading();
      selectedId = null;
      renderLibrary();
      replayButton.disabled = true;
      categoryEl.textContent = "";
      questionEl.textContent = "남은 질문이 없어요. 다시 연습하려면 열어본 기록을 초기화해 주세요.";
      questionEl.classList.add("placeholder");
      renderQuestionVisibility();
      updateStatus();
      return;
    }

    showQuestion(pool[Math.floor(Math.random() * pool.length)]);
  }

  const member = activityScope !== "guest";
  let resetting = false;

  function requestPractice(action, questionId) {
    return new Promise((resolve, reject) => {
      const channel = new MessageChannel();
      const timer = setTimeout(() => {
        channel.port1.close();
        reject(new Error("timeout"));
      }, 20000);
      channel.port1.onmessage = event => {
        clearTimeout(timer);
        channel.port1.close();
        if (event.data?.ok) resolve();
        else reject(new Error("request failed"));
      };
      window.parent.postMessage({
        type: "zzicgo:interview-practice", action, questionId, scope: activityScope,
      }, location.origin, [channel.port2]);
    });
  }

  function showQuestion(item) {
    if (resetting) return;
    selectedId = String(item.id);
    renderQuestionVisibility();
    if (!viewed.has(selectedId)) {
      viewed.add(selectedId);
      savePreference(viewedKey, JSON.stringify([...viewed]));
    }
    categoryEl.textContent = item.category;
    questionEl.textContent = item.question;
    questionEl.classList.remove("placeholder");
    replayButton.disabled = !(useLocalSpeech || speech);
    updateStatus();
    resetStopwatch();
    renderLibrary();
    const record = readTodayQuestions().filter(question => String(question.id) !== selectedId);
    savePreference(todayQuestionsKey(), JSON.stringify([{ ...item, openedAt: new Date().toISOString() }, ...record]));
    window.ZzicGoActivity?.complete("interview");
    if (member) {
      void requestPractice("open", Number(item.id)).catch(() => {
        $("practice-error").hidden = false;
        $("practice-error").textContent = "질문 기록을 서버에 저장하지 못했어요. 연결을 확인한 뒤 질문을 다시 열어 주세요.";
      });
    }
    updateTodayRecord();
    readQuestion(item.question);
  }

  const todayQuestionsKey = () => scopedKey(`interview.questions:${window.ZzicGoActivity?.dateKey()}`);

  function readTodayQuestions() {
    try {
      const record = JSON.parse(readPreference(todayQuestionsKey()) || "[]");
      return Array.isArray(record) ? record.filter(item => item && typeof item.question === "string") : [];
    } catch {
      return [];
    }
  }

  const todayTimeFormatter = new Intl.DateTimeFormat("ko-KR", {
    timeZone: "Asia/Seoul", hour: "numeric", minute: "2-digit",
  });

  function updateTodayRecord() {
    const activity = window.ZzicGoActivity;
    const completed = activity?.read()[activity.dateKey()]?.includes("interview") ?? false;
    const record = readTodayQuestions();
    $("today-record-status").textContent = `완료된 질문 ${record.length}개`;
    $("reset-today").disabled = resetting || (!member && !completed && record.length === 0);
    const visible = $("today-favorites-only").checked
      ? record.filter(item => favorites.has(String(item.id))) : record;
    $("today-question-list").replaceChildren(...visible.map(item => {
      const id = String(item.id);
      const row = libraryItem.content.firstElementChild.cloneNode(true);
      const button = row.querySelector(".question-select");
      const favorite = row.querySelector(".question-favorite");
      const openedAt = new Date(item.openedAt);
      const time = Number.isNaN(openedAt.getTime()) ? "시간 기록 없음" : todayTimeFormatter.format(openedAt);
      row.querySelector(".question-list-meta").textContent = [item.category, time].filter(Boolean).join(" · ");
      row.querySelector(".question-list-text").textContent = item.question;
      favorite.setAttribute("aria-label", `즐겨찾기: ${item.question}`);
      renderFavorite(favorite, favorites.has(id));
      favorite.addEventListener("click", () => {
        toggleFavorite(id);
        updateTodayRecord();
        const index = visible.indexOf(item);
        const replacement = $("today-question-list").children[index];
        (replacement?.querySelector(".question-favorite") ?? $("today-favorites-only")).focus();
      });
      button.addEventListener("click", () => {
        showQuestion(item);
        setLibraryOpen(false);
        questionCard.scrollIntoView({ block: "nearest" });
      });
      return row;
    }));
  }

  function selectLibraryView(showToday) {
    $("today-panel").hidden = !showToday;
    $("questions-panel").hidden = showToday;
    $("today-tab").setAttribute("aria-pressed", String(showToday));
    $("questions-tab").setAttribute("aria-pressed", String(!showToday));
    updateTodayRecord();
  }

  $("today-favorites-only").addEventListener("change", updateTodayRecord);
  $("today-tab").addEventListener("click", () => selectLibraryView(true));
  $("questions-tab").addEventListener("click", () => selectLibraryView(false));

  drawButton.addEventListener("click", draw);
  $("reset-today").addEventListener("click", async () => {
    if (resetting) return;
    resetting = true;
    $("reset-today").disabled = true;
    try {
      if (member) await requestPractice("reset");
      if (window.ZzicGoActivity?.scope() !== activityScope) return;
      savePreference(todayQuestionsKey(), "[]");
      window.ZzicGoActivity?.remove("interview");
      $("practice-error").hidden = true;
    } catch {
      $("practice-error").hidden = false;
      $("practice-error").textContent = "오늘 기록을 초기화하지 못했어요. 연결을 확인하고 다시 시도해 주세요.";
    } finally {
      resetting = false;
      updateTodayRecord();
    }
  });
  replayButton.addEventListener("click", () => readQuestion(questionEl.textContent));
  toggleQuestionButton.addEventListener("click", () => {
    questionHidden = !questionHidden;
    renderQuestionVisibility();
  });
  stopwatchToggle.addEventListener("click", toggleStopwatch);
  stopwatchReset.addEventListener("click", resetStopwatch);
  filterEl.addEventListener("change", updateStatus);
  favoriteCurrent.addEventListener("click", () => {
    if (selectedId !== null) toggleFavorite(selectedId);
  });
  favoritesOnly.addEventListener("change", renderLibrary);
  libraryToggle.addEventListener("click", () => { if (!libraryOpen) selectLibraryView(false); setLibraryOpen(!libraryOpen); });
  libraryClose.addEventListener("click", () => setLibraryOpen(false));
  libraryBackdrop.addEventListener("click", () => setLibraryOpen(false));
  narrowScreen.addEventListener("change", () => {
    main.inert = libraryOpen && narrowScreen.matches;
  });
  clearViewedButton.addEventListener("click", () => {
    viewed.clear();
    savePreference(viewedKey, JSON.stringify([]));
    renderLibrary();
    updateStatus();
  });
  document.addEventListener("keydown", (event) => {
    if (event.defaultPrevented || event.isComposing ||
        event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return;

    if (event.key === "Escape" && libraryOpen) {
      event.preventDefault();
      setLibraryOpen(false);
      return;
    }
    if (libraryOpen && narrowScreen.matches) return;

    const isSpace = event.code === "Space" || event.key === " ";
    const action = isSpace ? stopwatchToggle : event.key === "Enter" ? drawButton : null;
    if (!action || event.target.closest?.("input, select, textarea, [contenteditable], summary:focus-visible, #library-toggle:focus-visible, .question-favorite:focus-visible, #question-library button:focus-visible")) return;
    if (!isSpace && event.target.closest?.("button:focus-visible:not(#draw):not(#stopwatch-toggle)")) return;

    event.preventDefault();
    if (!event.repeat) action.click();
  });

  fetch(`${window.INTERVIEW_API_BASE_URL}/api/z1/interview/questions`)
    .then((response) => {
      if (!response.ok) throw new Error("질문 요청에 실패했습니다.");
      return response.json();
    })
    .then((data) => {
      questions = data.result || [];
      buildLibrary();
      if (questions.length === 0) {
        questionEl.textContent = "등록된 질문이 없어요.";
        updateStatus();
        return;
      }
      [...new Set(questions.map((item) => item.category))].forEach((category) => {
        const option = document.createElement("option");
        option.value = category;
        option.textContent = category;
        filterEl.append(option);
      });
      questionEl.textContent = "버튼을 눌러 질문을 뽑아 보세요";
      filterEl.disabled = false;
      drawButton.disabled = false;
      updateStatus();
    })
    .catch(() => {
      questionEl.textContent = "질문을 불러오지 못했어요. 잠시 후 다시 시도해 주세요.";
      libraryStatus.textContent = "질문을 불러오지 못했어요.";
    });
})();
