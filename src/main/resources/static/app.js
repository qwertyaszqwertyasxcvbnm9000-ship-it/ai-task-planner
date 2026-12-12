// AuraRoutine Frontend Application
document.addEventListener('DOMContentLoaded', () => {
  const state = {
    currentUser: null,
    pendingRegister: null,
    selectedDate: getTodayLocalDate(),
    tasks: [],
    anchors: [],
    profile: null,
    habitDrift: null,
    aiStatus: null,
    activeFeedbackTaskId: null,
    activeFeedbackCheckbox: null,
    selectedFeedbackRating: 'JUST_RIGHT',
    compactEmptyHours: false,
    hideCompletedTasks: false,
    uploadedFormatHint: 'AUTO',
    activeView: 'planner',
    analytics: null,
    editingTaskId: null,
    editingSubtasks: [],
    copilotHistory: [],
    pomodoro: {
      mode: 'FOCUS',
      status: 'IDLE',
      durations: { FOCUS: 25 * 60, SHORT_BREAK: 5 * 60, LONG_BREAK: 15 * 60 },
      remainingSeconds: 25 * 60,
      totalPhaseSeconds: 25 * 60,
      recordedPhaseSeconds: 0,
      endTimestampMs: null,
      intervalId: null,
      soundEnabled: true,
      linkedTaskId: '',
      sessionsToday: 0,
      focusSecondsToday: 0,
      taskFocusSeconds: {},
      cycleNumber: 1,
      baseDocTitle: document.title
    }
  };

  // Auth DOM Elements
  const authScreen = document.getElementById('auth-screen');
  const appShell = document.getElementById('app-shell');
  const authAlert = document.getElementById('auth-alert');
  const authAlertDot = document.getElementById('auth-alert-dot');
  const authAlertText = document.getElementById('auth-alert-text');
  const authLoginView = document.getElementById('auth-login-view');
  const authConfirmCreateView = document.getElementById('auth-confirm-create-view');
  const authRegisterView = document.getElementById('auth-register-view');
  const loginForm = document.getElementById('login-form');
  const loginIdentifier = document.getElementById('login-identifier');
  const loginPassword = document.getElementById('login-password');
  const loginSubmitBtn = document.getElementById('login-submit-btn');
  const registerForm = document.getElementById('register-form');
  const regUsername = document.getElementById('reg-username');
  const regFullname = document.getElementById('reg-fullname');
  const regEmail = document.getElementById('reg-email');
  const regPassword = document.getElementById('reg-password');
  const registerSubmitBtn = document.getElementById('register-submit-btn');
  const showRegisterBtn = document.getElementById('show-register-btn');
  const showLoginBtn = document.getElementById('show-login-btn');
  const confirmIdentifierLabel = document.getElementById('confirm-identifier-label');
  const confirmCreateYesBtn = document.getElementById('confirm-create-yes-btn');
  const confirmCreateNoBtn = document.getElementById('confirm-create-no-btn');
  const authAiDot = document.getElementById('auth-ai-dot');
  const authAiLabel = document.getElementById('auth-ai-label');
  const userProfilePill = document.getElementById('user-profile-pill');
  const logoutBtn = document.getElementById('logout-btn');

  // DOM Elements
  const dateInput = document.getElementById('current-date-input');
  const prevDayBtn = document.getElementById('prev-day-btn');
  const nextDayBtn = document.getElementById('next-day-btn');
  const smartScheduleBtn = document.getElementById('smart-schedule-btn');
  const exportIcsBtn = document.getElementById('export-ics-btn');
  const aiStatusBadge = document.getElementById('ai-status-badge');
  const aiModelLabel = document.getElementById('ai-model-label');
  const openSettingsBtn = document.getElementById('open-settings-btn');
  const newTaskForm = document.getElementById('new-task-form');
  const unscheduledQueue = document.getElementById('unscheduled-queue');
  const timelineScroll = document.getElementById('timeline-scroll-container');
  const timelineDateTitle = document.getElementById('timeline-date-title');
  const timelineSubtitle = document.getElementById('timeline-subtitle');
  const overallAlignmentBadge = document.getElementById('overall-alignment-badge');
  const toggleCompactBtn = document.getElementById('toggle-compact-btn');
  const toggleHideCompletedBtn = document.getElementById('toggle-hide-completed-btn');

  // Anchors DOM
  const anchorsList = document.getElementById('anchors-list');
  const addAnchorToggleBtn = document.getElementById('add-anchor-toggle-btn');
  const customAnchorForm = document.getElementById('custom-anchor-form');
  const cancelAnchorBtn = document.getElementById('cancel-anchor-btn');

  // Analytics DOM
  const circadianChart = document.getElementById('circadian-chart');
  const chronotypeBadge = document.getElementById('chronotype-badge');
  const profileWindowSummary = document.getElementById('profile-window-summary');
  const multipliersList = document.getElementById('multipliers-list');
  const metricDriftPct = document.getElementById('metric-drift-pct');
  const metricAccuracyPct = document.getElementById('metric-accuracy-pct');
  const habitInsightsContainer = document.getElementById('habit-insights-container');

  // Routine Upload DOM
  const routineUploadText = document.getElementById('routine-upload-text');
  const routineFileInput = document.getElementById('routine-file-input');
  const routineDropzone = document.getElementById('routine-dropzone');
  const dropzoneLabel = document.getElementById('dropzone-label');
  const submitRoutineUploadBtn = document.getElementById('submit-routine-upload-btn');
  const loadSampleRoutineBtn = document.getElementById('load-sample-routine-btn');
  const loadSampleTextBtn = document.getElementById('load-sample-text-btn');

  // Feedback Modal DOM
  const feedbackModal = document.getElementById('feedback-modal');
  const modalTaskTitle = document.getElementById('modal-task-title');
  const modalActualMinutes = document.getElementById('modal-actual-minutes');
  const modalNotes = document.getElementById('modal-notes');
  const closeFeedbackModalBtn = document.getElementById('close-feedback-modal-btn');
  const cancelFeedbackBtn = document.getElementById('cancel-feedback-btn');
  const saveFeedbackBtn = document.getElementById('save-feedback-btn');
  const feedbackOptionBtns = document.querySelectorAll('.feedback-btn');

  // Settings Modal DOM
  const settingsModal = document.getElementById('settings-modal');
  const settingsForm = document.getElementById('settings-form');
  const closeSettingsModalBtn = document.getElementById('close-settings-modal-btn');
  const cancelSettingsBtn = document.getElementById('cancel-settings-btn');
  const settingWakeTime = document.getElementById('setting-wake-time');
  const settingSleepTime = document.getElementById('setting-sleep-time');
  const settingChronotype = document.getElementById('setting-chronotype');
  const settingBufferMins = document.getElementById('setting-buffer-mins');
  const settingOllamaModel = document.getElementById('setting-ollama-model');
  const settingOllamaUrl = document.getElementById('setting-ollama-url');

  // Pomodoro Sidebar DOM
  const pomodoroSoundBtn = document.getElementById('pomodoro-sound-btn');
  const pomodoroStatusBadge = document.getElementById('pomodoro-status-badge');
  const pomodoroModeBtns = document.querySelectorAll('.pomodoro-mode-btn');
  const pomodoroRingProgress = document.getElementById('pomodoro-ring-progress');
  const pomodoroCycleCount = document.getElementById('pomodoro-cycle-count');
  const pomodoroDisplay = document.getElementById('pomodoro-display');
  const pomodoroMinusBtn = document.getElementById('pomodoro-minus-btn');
  const pomodoroPlusBtn = document.getElementById('pomodoro-plus-btn');
  const pomodoroModeCaption = document.getElementById('pomodoro-mode-caption');
  const pomodoroPresetBtns = document.querySelectorAll('.pomodoro-preset-btn');
  const pomodoroTaskSelect = document.getElementById('pomodoro-task-select');
  const pomodoroCompleteTaskBtn = document.getElementById('pomodoro-complete-task-btn');
  const pomodoroToggleBtn = document.getElementById('pomodoro-toggle-btn');
  const pomodoroResetBtn = document.getElementById('pomodoro-reset-btn');
  const pomodoroSkipBtn = document.getElementById('pomodoro-skip-btn');
  const pomodoroSummarySessions = document.getElementById('pomodoro-summary-sessions');
  const pomodoroSummaryMinutes = document.getElementById('pomodoro-summary-minutes');

  // PulseSched AI Copilot DOM
  const aiCopilotPopover = document.getElementById('ai-copilot-popover');
  const aiCopilotFab = document.getElementById('ai-copilot-fab');
  const aiCopilotCloseBtn = document.getElementById('ai-copilot-close-btn');
  const aiFabIconOpen = document.getElementById('ai-fab-icon-open');
  const aiFabIconClose = document.getElementById('ai-fab-icon-close');
  const aiFabDot = document.getElementById('ai-fab-dot');
  const aiCopilotBadge = document.getElementById('ai-copilot-badge');
  const aiChatThread = document.getElementById('ai-chat-thread');
  const aiChatForm = document.getElementById('ai-chat-form');
  const aiChatInput = document.getElementById('ai-chat-input');
  const aiVoiceBtn = document.getElementById('ai-voice-btn');
  const aiVoiceStatus = document.getElementById('ai-voice-status');
  const aiVoiceStatusText = document.getElementById('ai-voice-status-text');
  const aiChatSendBtn = document.getElementById('ai-chat-send-btn');
  const aiSuggestionBtns = document.querySelectorAll('.ai-chip');
  const aiCopilotUndoBtn = document.getElementById('ai-copilot-undo-btn');

  // View Switcher & Weekly Analytics DOM
  const viewPlannerBtn = document.getElementById('view-planner-btn');
  const viewAnalyticsBtn = document.getElementById('view-analytics-btn');
  const plannerView = document.getElementById('planner-view');
  const analyticsView = document.getElementById('analytics-view');
  const analyticsRefreshBtn = document.getElementById('analytics-refresh-btn');
  const analyticsTotalCompleted = document.getElementById('analytics-total-completed');
  const analyticsTotalFocus = document.getElementById('analytics-total-focus');
  const analyticsTotalPomo = document.getElementById('analytics-total-pomo');
  const analyticsAccuracy = document.getElementById('analytics-accuracy');
  const analyticsWeeklyChart = document.getElementById('analytics-weekly-chart');
  const analyticsCategoriesList = document.getElementById('analytics-categories-list');

  // Direct Task Edit & Subtasks Modal DOM
  const editTaskModal = document.getElementById('edit-task-modal');
  const editTaskForm = document.getElementById('edit-task-form');
  const closeEditTaskModalBtn = document.getElementById('close-edit-task-modal-btn');
  const cancelEditTaskBtn = document.getElementById('cancel-edit-task-btn');
  const editTaskTitle = document.getElementById('edit-task-title');
  const editTaskMinutes = document.getElementById('edit-task-minutes');
  const editTaskStartTime = document.getElementById('edit-task-start-time');
  const editTaskCategory = document.getElementById('edit-task-category');
  const editTaskPriority = document.getElementById('edit-task-priority');
  const editTaskEnergy = document.getElementById('edit-task-energy');
  const editSubtasksList = document.getElementById('edit-subtasks-list');
  const editSubtaskInput = document.getElementById('edit-subtask-input');
  const editSubtaskAddBtn = document.getElementById('edit-subtask-add-btn');

  let copilotRecognition = null;
  let copilotListening = false;

  // Initialize
  dateInput.value = state.selectedDate;
  updateExportLink();
  initEventListeners();
  checkAiStatus();
  checkSession();

  function getTodayLocalDate() {
    const now = new Date();
    const offsetMs = now.getTimezoneOffset() * 60000;
    return new Date(now.getTime() - offsetMs).toISOString().split('T')[0];
  }

  function initEventListeners() {
    // Auth listeners
    loginForm.addEventListener('submit', handleLogin);
    registerForm.addEventListener('submit', handleRegister);
    logoutBtn.addEventListener('click', handleLogout);

    showRegisterBtn.addEventListener('click', () => {
      clearAuthAlert();
      showAuthView('register');
      regUsername.focus();
    });

    showLoginBtn.addEventListener('click', () => {
      clearAuthAlert();
      showAuthView('login');
      loginIdentifier.focus();
    });

    confirmCreateYesBtn.addEventListener('click', () => {
      clearAuthAlert();
      if (state.pendingRegister) {
        const idVal = state.pendingRegister.identifier || '';
        if (idVal.includes('@')) {
          regEmail.value = idVal;
          regUsername.value = idVal.split('@')[0].replace(/[^a-zA-Z0-9_.-]/g, '');
        } else {
          regUsername.value = idVal;
          regEmail.value = '';
        }
        regPassword.value = state.pendingRegister.password || '';
      }
      showAuthView('register');
      if (!regUsername.value) regUsername.focus();
      else if (!regFullname.value) regFullname.focus();
      else if (!regEmail.value) regEmail.focus();
      else regPassword.focus();
    });

    confirmCreateNoBtn.addEventListener('click', () => {
      clearAuthAlert();
      state.pendingRegister = null;
      loginPassword.value = '';
      showAuthView('login');
      loginIdentifier.focus();
    });

    dateInput.addEventListener('change', (e) => {
      state.selectedDate = e.target.value;
      updateExportLink();
      loadTasks();
    });

    prevDayBtn.addEventListener('click', () => shiftDate(-1));
    nextDayBtn.addEventListener('click', () => shiftDate(1));
    smartScheduleBtn.addEventListener('click', handleSmartSchedule);
    newTaskForm.addEventListener('submit', handleCreateTask);

    // Timeline view toggles
    toggleCompactBtn.addEventListener('click', () => {
      state.compactEmptyHours = !state.compactEmptyHours;
      toggleCompactBtn.classList.toggle('active', state.compactEmptyHours);
      renderTimeline();
    });

    toggleHideCompletedBtn.addEventListener('click', () => {
      state.hideCompletedTasks = !state.hideCompletedTasks;
      toggleHideCompletedBtn.classList.toggle('active', state.hideCompletedTasks);
      renderTimeline();
    });

    // Custom routine anchor inline form
    addAnchorToggleBtn.addEventListener('click', () => {
      const hidden = customAnchorForm.classList.toggle('hidden');
      if (!hidden) {
        document.getElementById('anchor-name').focus();
      }
    });

    cancelAnchorBtn.addEventListener('click', () => {
      customAnchorForm.classList.add('hidden');
      customAnchorForm.reset();
    });

    customAnchorForm.addEventListener('submit', handleCreateAnchor);

    // Routine samples & drag/drop upload
    loadSampleRoutineBtn.addEventListener('click', () => {
      state.uploadedFormatHint = 'CSV';
      routineUploadText.value =
`Name,StartTime,EndTime,Category,Flexible
Morning Walk & Hydration,06:30,07:15,HEALTH_FITNESS,false
Breakfast & News,07:15,08:00,REST_LEISURE,false
Daily Engineering Standup,09:30,10:00,ADMINISTRATIVE,false
Lunch & Power Walk,12:30,13:30,REST_LEISURE,false
Gym Strength Session,17:30,18:45,HEALTH_FITNESS,true
Dinner & Family Time,19:30,20:30,REST_LEISURE,false
Night Reading & Sleep,22:45,23:30,REST_LEISURE,false`;
    });

    loadSampleTextBtn.addEventListener('click', () => {
      state.uploadedFormatHint = 'TEXT';
      routineUploadText.value =
`Here is my typical weekday routine:
I usually wake up around 6:45 AM and prepare coffee.
Gym or morning run is from 7:15 AM to 8:15 AM.
My team standup is fixed at 10:00 AM every day.
I like eating lunch around 12:45 PM to 1:45 PM.
My afternoon energy dips between 2pm and 3:30pm, so I prefer light tasks or meetings then.
Evening workout or family walk around 6:00 PM.
Dinner around 8:00 PM and bedtime by 11:15 PM.`;
    });

    routineUploadText.addEventListener('input', () => {
      state.uploadedFormatHint = 'AUTO';
    });

    routineFileInput.addEventListener('change', (e) => {
      if (e.target.files && e.target.files[0]) {
        readRoutineFile(e.target.files[0]);
      }
    });

    routineDropzone.addEventListener('dragover', (e) => {
      e.preventDefault();
      routineDropzone.classList.add('dragover');
    });

    routineDropzone.addEventListener('dragleave', () => {
      routineDropzone.classList.remove('dragover');
    });

    routineDropzone.addEventListener('drop', (e) => {
      e.preventDefault();
      routineDropzone.classList.remove('dragover');
      if (e.dataTransfer.files && e.dataTransfer.files[0]) {
        readRoutineFile(e.dataTransfer.files[0]);
      }
    });

    submitRoutineUploadBtn.addEventListener('click', handleRoutineUpload);

    // Feedback Modal events
    closeFeedbackModalBtn.addEventListener('click', cancelFeedbackModal);
    cancelFeedbackBtn.addEventListener('click', cancelFeedbackModal);
    feedbackModal.addEventListener('click', (e) => {
      if (e.target === feedbackModal) cancelFeedbackModal();
    });

    feedbackOptionBtns.forEach(btn => {
      btn.addEventListener('click', () => {
        feedbackOptionBtns.forEach(b => {
          b.classList.remove('active');
          b.setAttribute('aria-pressed', 'false');
        });
        btn.classList.add('active');
        btn.setAttribute('aria-pressed', 'true');
        state.selectedFeedbackRating = btn.getAttribute('data-rating');
      });
    });

    saveFeedbackBtn.addEventListener('click', handleSaveFeedback);

    // Settings Modal events
    openSettingsBtn.addEventListener('click', openSettingsModal);
    aiStatusBadge.addEventListener('click', openSettingsModal);
    closeSettingsModalBtn.addEventListener('click', () => settingsModal.classList.remove('active'));
    cancelSettingsBtn.addEventListener('click', () => settingsModal.classList.remove('active'));
    settingsModal.addEventListener('click', (e) => {
      if (e.target === settingsModal) settingsModal.classList.remove('active');
    });
    settingsForm.addEventListener('submit', handleSaveSettings);

    // Pomodoro Sidebar events
    pomodoroModeBtns.forEach(btn => {
      btn.addEventListener('click', () => {
        setPomodoroMode(btn.getAttribute('data-mode'), true);
      });
    });
    pomodoroPresetBtns.forEach(btn => {
      btn.addEventListener('click', () => {
        const focusMins = parseInt(btn.getAttribute('data-focus'), 10);
        const shortMins = parseInt(btn.getAttribute('data-short'), 10);
        const longMins = parseInt(btn.getAttribute('data-long'), 10);
        applyPomodoroPreset(focusMins, shortMins, longMins);
      });
    });
    pomodoroMinusBtn.addEventListener('click', () => adjustPomodoroMinutes(-5));
    pomodoroPlusBtn.addEventListener('click', () => adjustPomodoroMinutes(5));
    pomodoroToggleBtn.addEventListener('click', togglePomodoro);
    pomodoroResetBtn.addEventListener('click', resetPomodoro);
    pomodoroSkipBtn.addEventListener('click', () => skipPomodoroPhase());
    pomodoroSoundBtn.addEventListener('click', togglePomodoroSound);
    pomodoroTaskSelect.addEventListener('change', (e) => {
      state.pomodoro.linkedTaskId = e.target.value;
      savePomodoroState();
      renderPomodoro();
    });
    pomodoroCompleteTaskBtn.addEventListener('click', completeLinkedPomodoroTask);

    // PulseSched AI Copilot events
    if (aiCopilotFab) {
      aiCopilotFab.addEventListener('click', () => {
        const isClosed = aiCopilotPopover && aiCopilotPopover.classList.contains('hidden');
        toggleCopilotPopover(isClosed);
      });
    }
    if (aiCopilotCloseBtn) {
      aiCopilotCloseBtn.addEventListener('click', () => toggleCopilotPopover(false));
    }
    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape' && aiCopilotPopover && !aiCopilotPopover.classList.contains('hidden')) {
        toggleCopilotPopover(false);
      }
    });
    if (aiVoiceBtn) {
      aiVoiceBtn.addEventListener('click', toggleCopilotVoice);
    }
    if (aiChatForm) {
      aiChatForm.addEventListener('submit', (e) => {
        e.preventDefault();
        stopCopilotVoice();
        const msg = aiChatInput.value.trim();
        if (!msg) return;
        aiChatInput.value = '';
        sendCopilotPrompt(msg);
      });
    }
    aiSuggestionBtns.forEach(chip => {
      chip.addEventListener('click', () => {
        stopCopilotVoice();
        const cmd = chip.getAttribute('data-cmd');
        if (cmd) sendCopilotPrompt(cmd);
      });
    });
    if (aiCopilotUndoBtn) {
      aiCopilotUndoBtn.addEventListener('click', handleCopilotUndo);
    }

    // View Switcher & Weekly Analytics events
    if (viewPlannerBtn) viewPlannerBtn.addEventListener('click', () => switchDashboardView('planner'));
    if (viewAnalyticsBtn) viewAnalyticsBtn.addEventListener('click', () => switchDashboardView('analytics'));
    if (analyticsRefreshBtn) analyticsRefreshBtn.addEventListener('click', loadWeeklyAnalytics);

    // Task Edit & Subtasks Modal events
    if (closeEditTaskModalBtn) closeEditTaskModalBtn.addEventListener('click', closeEditTaskModal);
    if (cancelEditTaskBtn) cancelEditTaskBtn.addEventListener('click', closeEditTaskModal);
    if (editTaskModal) {
      editTaskModal.addEventListener('click', (e) => {
        if (e.target === editTaskModal) closeEditTaskModal();
      });
    }
    if (editTaskForm) editTaskForm.addEventListener('submit', handleSaveTaskEdit);
    if (editSubtaskAddBtn) editSubtaskAddBtn.addEventListener('click', addSubtaskDraft);
    if (editSubtaskInput) {
      editSubtaskInput.addEventListener('keydown', (e) => {
        if (e.key === 'Enter') {
          e.preventDefault();
          addSubtaskDraft();
        }
      });
    }

    // Keyboard shortcuts (safe when not typing in inputs or inside modals)
    document.addEventListener('keydown', (e) => {
      if (!state.currentUser || e.ctrlKey || e.metaKey || e.altKey) return;
      const tag = document.activeElement ? document.activeElement.tagName : '';
      if (['INPUT', 'TEXTAREA', 'SELECT'].includes(tag)) return;
      if (document.querySelector('.modal-overlay.active')) {
        if (e.key === 'Escape') {
          closeEditTaskModal();
          cancelFeedbackModal();
          settingsModal.classList.remove('active');
        }
        return;
      }

      const key = e.key.toLowerCase();
      if (key === 'n') {
        e.preventDefault();
        switchDashboardView('planner');
        const titleEl = document.getElementById('task-title');
        if (titleEl) titleEl.focus();
      } else if (e.key === '/') {
        e.preventDefault();
        const isClosed = aiCopilotPopover && aiCopilotPopover.classList.contains('hidden');
        toggleCopilotPopover(isClosed);
      } else if (key === 'p') {
        e.preventDefault();
        togglePomodoro();
      }
    });
  }

  function readRoutineFile(file) {
    const reader = new FileReader();
    reader.onload = (ev) => {
      routineUploadText.value = ev.target.result || '';
      const nameLower = file.name.toLowerCase();
      if (nameLower.endsWith('.csv')) state.uploadedFormatHint = 'CSV';
      else if (nameLower.endsWith('.json')) state.uploadedFormatHint = 'JSON';
      else if (nameLower.endsWith('.ics')) state.uploadedFormatHint = 'ICS';
      else state.uploadedFormatHint = 'AUTO';

      dropzoneLabel.innerHTML = `Loaded <strong class="text-[#222222] underline">${escapeHtml(file.name)}</strong> — ready to analyze`;
      showToast(`Loaded ${file.name}. Click "Analyze & Learn Routine" to apply.`);
    };
    reader.readAsText(file);
  }

  function shiftDate(days) {
    const [y, m, d] = state.selectedDate.split('-').map(Number);
    const dt = new Date(Date.UTC(y, m - 1, d + days));
    state.selectedDate = dt.toISOString().split('T')[0];
    dateInput.value = state.selectedDate;
    updateExportLink();
    loadTasks();
  }

  function updateExportLink() {
    exportIcsBtn.href = `/api/calendar/export.ics?date=${state.selectedDate}`;
  }

  function showAuthView(viewName) {
    authLoginView.classList.toggle('hidden', viewName !== 'login');
    authConfirmCreateView.classList.toggle('hidden', viewName !== 'confirm');
    authRegisterView.classList.toggle('hidden', viewName !== 'register');
  }

  function showAuthAlert(message, isSuccess = false) {
    authAlertText.textContent = message;
    authAlertDot.style.backgroundColor = isSuccess ? '#7bc795' : '#b0705f';
    authAlert.classList.remove('hidden');
  }

  function clearAuthAlert() {
    authAlert.classList.add('hidden');
    authAlertText.textContent = '';
  }

  async function apiFetch(url, options = {}) {
    const res = await fetch(url, { credentials: 'same-origin', ...options });
    if (res.status === 401) {
      exitToLogin('Your session expired. Please sign in again.');
      throw new Error('Unauthorized');
    }
    return res;
  }

  async function checkSession() {
    try {
      const res = await fetch('/api/auth/me', { credentials: 'same-origin' });
      if (res.ok) {
        const data = await res.json();
        if (data.authenticated && data.user) {
          await enterAuthenticatedApp(data.user);
          return;
        }
      }
    } catch (err) {
      console.warn('Session check error', err);
    }
    showAuthView('login');
    authScreen.classList.remove('hidden');
    appShell.classList.add('hidden');
  }

  async function enterAuthenticatedApp(user) {
    state.currentUser = user;
    state.pendingRegister = null;
    clearAuthAlert();
    const display = user.fullName && user.fullName !== user.username
      ? `${user.fullName} (@${user.username})`
      : `@${user.username}`;
    userProfilePill.textContent = display;

    authScreen.classList.add('hidden');
    appShell.classList.remove('hidden');
    await loadAll();
    restorePomodoroState();
  }

  function exitToLogin(noticeMsg) {
    stopPomodoroInterval();
    state.pomodoro.status = 'IDLE';
    state.pomodoro.endTimestampMs = null;
    document.title = state.pomodoro.baseDocTitle;
    state.currentUser = null;
    state.tasks = [];
    state.anchors = [];
    state.profile = null;
    state.habitDrift = null;
    state.analytics = null;
    state.copilotHistory = [];
    if (aiCopilotUndoBtn) aiCopilotUndoBtn.classList.add('hidden');
    switchDashboardView('planner');
    appShell.classList.add('hidden');
    authScreen.classList.remove('hidden');
    showAuthView('login');
    loginForm.reset();
    registerForm.reset();
    toggleCopilotPopover(false);
    resetAiCopilotThread();
    if (noticeMsg) showAuthAlert(noticeMsg, false);
  }

  async function handleLogin(e) {
    e.preventDefault();
    clearAuthAlert();
    const identifier = loginIdentifier.value.trim();
    const password = loginPassword.value;
    if (!identifier || !password) return;

    loginSubmitBtn.disabled = true;
    loginSubmitBtn.innerHTML = '<span>Signing in...</span>';
    try {
      const res = await fetch('/api/auth/login', {
        method: 'POST',
        credentials: 'same-origin',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ identifier, password })
      });
      const data = await res.json();

      if (res.ok && data.authenticated && data.user) {
        await enterAuthenticatedApp(data.user);
        showToast(`Welcome back, ${data.user.fullName || data.user.username}!`);
      } else if (res.status === 404 || data.error === 'USER_NOT_FOUND') {
        state.pendingRegister = { identifier, password };
        confirmIdentifierLabel.textContent = identifier;
        showAuthView('confirm');
      } else {
        showAuthAlert(data.message || 'Sign in failed.');
      }
    } catch (err) {
      console.error('Login error', err);
      showAuthAlert('Could not reach the server. Please check if PulseSched is running.');
    } finally {
      loginSubmitBtn.disabled = false;
      loginSubmitBtn.innerHTML = '<span>Sign In</span><span>→</span>';
    }
  }

  async function handleRegister(e) {
    e.preventDefault();
    clearAuthAlert();
    const username = regUsername.value.trim();
    const fullName = regFullname.value.trim();
    const email = regEmail.value.trim();
    const password = regPassword.value;

    registerSubmitBtn.disabled = true;
    registerSubmitBtn.innerHTML = '<span>Creating profile...</span>';
    try {
      const res = await fetch('/api/auth/register', {
        method: 'POST',
        credentials: 'same-origin',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username, fullName, email, password })
      });
      const data = await res.json();

      if (res.ok && data.authenticated && data.user) {
        await enterAuthenticatedApp(data.user);
        showToast(`Profile created for ${data.user.fullName || data.user.username}!`);
      } else {
        showAuthAlert(data.message || 'Could not create profile.');
      }
    } catch (err) {
      console.error('Registration error', err);
      showAuthAlert('Failed to create profile.');
    } finally {
      registerSubmitBtn.disabled = false;
      registerSubmitBtn.innerHTML = '<span>Create Profile &amp; Enter</span><span>→</span>';
    }
  }

  async function handleLogout() {
    try {
      await fetch('/api/auth/logout', { method: 'POST', credentials: 'same-origin' });
    } catch (err) {
      console.warn('Logout request error', err);
    }
    exitToLogin();
  }

  async function loadAll() {
    await Promise.all([
      checkAiStatus(),
      loadProfile(),
      loadAnchors(),
      loadTasks(),
      loadHabitDrift()
    ]);
    renderHabitDrift();
  }

  async function checkAiStatus() {
    try {
      const res = await fetch('/api/ai/status');
      const data = await res.json();
      state.aiStatus = data;

      const dot = aiStatusBadge.querySelector('.status-dot');
      if (data.ollamaAvailable) {
        dot.className = 'status-dot';
        aiModelLabel.textContent = `Ollama: ${data.activeModel}`;
        aiStatusBadge.title = `Connected to local open-source LLM (${data.activeModel}) — click to configure`;
        if (authAiDot && authAiLabel) {
          authAiDot.style.backgroundColor = '#2b9358';
          authAiLabel.textContent = `OLLAMA • ${String(data.activeModel).toUpperCase()}`;
        }
        if (aiCopilotBadge) {
          aiCopilotBadge.textContent = `Ollama • ${data.activeModel}`;
          aiCopilotBadge.className = 'badge whitespace-nowrap bg-[#AAEEC4] text-[#222222]';
        }
        if (aiFabDot) {
          aiFabDot.style.backgroundColor = '#16A34A';
        }
      } else {
        dot.className = 'status-dot offline';
        aiModelLabel.textContent = 'Java Heuristics Engine';
        aiStatusBadge.title = 'Pure Java Circadian Engine active — click to configure Ollama';
        if (authAiDot && authAiLabel) {
          authAiDot.style.backgroundColor = '#8a8a8a';
          authAiLabel.textContent = 'JAVA HEURISTICS ENGINE';
        }
        if (aiCopilotBadge) {
          aiCopilotBadge.textContent = 'Heuristics';
          aiCopilotBadge.className = 'badge whitespace-nowrap bg-[#FFF083] text-[#222222]';
        }
        if (aiFabDot) {
          aiFabDot.style.backgroundColor = '#FA5D29';
        }
      }
    } catch (err) {
      console.warn('AI Status check error', err);
    }
  }

  async function loadProfile() {
    try {
      const res = await apiFetch('/api/routine/profile');
      state.profile = await res.json();
      renderCircadianChart();
      renderMultipliers();
      renderHabitDrift();
      if (state.profile.chronotype) {
        chronotypeBadge.textContent = state.profile.chronotype;
      }
      if (profileWindowSummary && state.profile) {
        const wake = state.profile.wakeTime || '07:00';
        const sleep = state.profile.sleepTime || '23:00';
        const buf = state.profile.defaultBufferMinutes ?? 15;
        profileWindowSummary.textContent = `Wake ${wake} • Sleep ${sleep} • ${buf}m buffer`;
      }
    } catch (err) {
      console.error('Failed to load profile', err);
    }
  }

  async function loadAnchors() {
    try {
      const res = await apiFetch('/api/routine/anchors');
      state.anchors = await res.json();
      renderAnchors();
    } catch (err) {
      console.error('Failed to load anchors', err);
    }
  }

  async function loadTasks() {
    try {
      timelineDateTitle.textContent = `Schedule for ${formatDisplayDate(state.selectedDate)}`;
      const res = await apiFetch(`/api/tasks/day?date=${state.selectedDate}`);
      state.tasks = await res.json();
      renderTimeline();
    } catch (err) {
      console.error('Failed to load tasks', err);
    }
  }

  async function loadHabitDrift() {
    try {
      const res = await apiFetch('/api/routine/drift');
      state.habitDrift = await res.json();
      renderHabitDrift();
    } catch (err) {
      console.error('Failed to load drift report', err);
    }
  }

  function renderAnchors() {
    anchorsList.innerHTML = '';
    if (!state.anchors || state.anchors.length === 0) {
      anchorsList.innerHTML = '<p class="text-xs text-[#666666]">No routine anchors defined.</p>';
      return;
    }

    state.anchors.forEach(a => {
      const item = document.createElement('div');
      item.className = 'anchor-item';
      item.innerHTML = `
        <div class="min-w-0 flex-1">
          <strong class="block truncate font-medium text-[#222222]">${escapeHtml(a.name)}</strong>
          <div class="text-xs text-[#666666]">${escapeHtml(a.category || 'ROUTINE')} • ${a.flexible ? 'Flexible' : 'Fixed'}</div>
        </div>
        <div class="flex shrink-0 items-center gap-2">
          <span class="anchor-time">${escapeHtml(a.startTime)} - ${escapeHtml(a.endTime)}</span>
          <button type="button" class="delete-anchor-btn rounded px-1.5 py-0.5 text-xs text-[#777777] transition hover:bg-[#ededed] hover:text-[#fa5d29]" data-id="${escapeHtml(a.id)}" title="Remove anchor" aria-label="Remove anchor">✕</button>
        </div>
      `;

      const delBtn = item.querySelector('.delete-anchor-btn');
      delBtn.addEventListener('click', () => handleDeleteAnchor(a.id));
      anchorsList.appendChild(item);
    });
  }

  function getActiveDayOfWeekName(dateStr) {
    const [y, m, d] = dateStr.split('-').map(Number);
    const dayIdx = new Date(Date.UTC(y, m - 1, d)).getUTCDay();
    return ['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'][dayIdx];
  }

  function renderUnscheduledQueue(unscheduledTasks) {
    if (!unscheduledTasks || unscheduledTasks.length === 0) {
      unscheduledQueue.classList.add('hidden');
      unscheduledQueue.innerHTML = '';
      return;
    }

    unscheduledQueue.classList.remove('hidden');
    unscheduledQueue.innerHTML = `
      <div class="mb-2 flex flex-wrap items-center justify-between gap-2">
        <span class="text-xs font-semibold uppercase tracking-wider text-[#c93e12]">Unscheduled / Pending Queue (${unscheduledTasks.length})</span>
        <div class="flex items-center gap-2">
          <button type="button" id="rollover-overflow-btn" class="rounded border border-[#E8D5CF] bg-white px-2.5 py-1 text-[11px] font-semibold text-[#222222] transition hover:border-[#222222] hover:bg-[#EDEDED]">
            Move overflow to tomorrow →
          </button>
          <span class="hidden text-xs text-[#666666] sm:inline">or click "Smart Schedule Day"</span>
        </div>
      </div>
      <div class="flex flex-col gap-1.5" id="unscheduled-queue-items"></div>
    `;

    const rolloverBtn = unscheduledQueue.querySelector('#rollover-overflow-btn');
    if (rolloverBtn) {
      rolloverBtn.addEventListener('click', handleRolloverOverflow);
    }

    const listEl = unscheduledQueue.querySelector('#unscheduled-queue-items');
    unscheduledTasks.forEach(t => {
      const row = document.createElement('div');
      row.className = 'flex items-center justify-between gap-2 rounded-lg border border-black/10 bg-white px-3 py-2 text-xs';
      const isRescheduled = t.status === 'RESCHEDULED';
      const subs = t.subtasks || [];
      const subDone = subs.filter(s => s.done).length;
      row.innerHTML = `
        <div class="min-w-0 flex-1">
          <div class="flex items-center gap-2">
            <button type="button" class="edit-task-title-btn truncate text-left font-medium text-[#222222] hover:underline">${escapeHtml(t.title)}</button>
            <span class="badge ${getCategoryBadgeClass(t.category)}">${escapeHtml(t.category || 'DEEP_WORK')}</span>
            ${isRescheduled ? '<span class="badge bg-[#ffc5b1] text-[#6d2007]">Overflow</span>' : ''}
            ${subs.length > 0 ? `<span class="badge bg-[#EDEDED] text-[#222222]">${subDone}/${subs.length} subtasks</span>` : ''}
          </div>
          <div class="mt-0.5 text-[11px] text-[#666666]">
            ${t.estimatedMinutes}m • Priority: ${escapeHtml(t.priority || 'MEDIUM')} • Load: ${escapeHtml(t.energyDemand || 'MEDIUM')}
            ${t.reasoning ? ` • <span class="font-medium text-[#c93e12]">${escapeHtml(t.reasoning)}</span>` : ''}
          </div>
        </div>
        <div class="flex shrink-0 items-center gap-1">
          <button type="button" class="edit-task-btn rounded bg-[#F8F8F8] px-2 py-1 text-[11px] font-semibold text-[#222222] transition hover:bg-[#EDEDED]" title="Edit task &amp; subtasks">✎ Edit</button>
          <button type="button" class="focus-task-btn rounded bg-[#EDEDED] px-2 py-1 text-[11px] font-semibold text-[#222222] transition hover:bg-[#222222] hover:text-white" title="Start Pomodoro focus on this task">▶ Focus</button>
          <button type="button" class="delete-task-btn rounded px-2 py-1 text-[#777777] transition hover:bg-[#ededed] hover:text-[#fa5d29]" title="Delete task" aria-label="Delete task">✕</button>
        </div>
      `;
      row.querySelector('.edit-task-title-btn').addEventListener('click', () => openEditTaskModal(t));
      row.querySelector('.edit-task-btn').addEventListener('click', () => openEditTaskModal(t));
      row.querySelector('.focus-task-btn').addEventListener('click', () => focusTaskInPomodoro(t.id));
      row.querySelector('.delete-task-btn').addEventListener('click', () => handleDeleteTask(t.id));
      listEl.appendChild(row);
    });
  }

  function renderTimeline() {
    timelineScroll.innerHTML = '';
    syncPomodoroTaskSelect();

    let startHour = 7;
    let endHour = 23;
    if (state.profile && state.profile.wakeTime) {
      startHour = Math.max(0, parseInt(state.profile.wakeTime.split(':')[0], 10));
    }
    if (state.profile && state.profile.sleepTime) {
      endHour = Math.min(23, parseInt(state.profile.sleepTime.split(':')[0], 10));
    }

    const activeDow = getActiveDayOfWeekName(state.selectedDate);
    const activeAnchors = (state.anchors || []).filter(a =>
      !a.daysOfWeek || a.daysOfWeek.length === 0 || a.daysOfWeek.includes(activeDow)
    );

    const visibleTasks = (state.tasks || []).filter(t =>
      !(state.hideCompletedTasks && t.status === 'COMPLETED')
    );

    const unscheduledTasks = visibleTasks.filter(t => !t.scheduledStartTime || t.status === 'RESCHEDULED');
    const scheduledTasks = visibleTasks.filter(t => t.scheduledStartTime && t.status !== 'RESCHEDULED');

    renderUnscheduledQueue(unscheduledTasks);

    const totalScheduledAll = (state.tasks || []).filter(t => t.scheduledStartTime && t.status !== 'RESCHEDULED').length;
    if (totalScheduledAll === 0 && (state.tasks || []).length > 0) {
      timelineSubtitle.textContent = `${state.tasks.length} pending tasks need AI scheduling. Click "Smart Schedule Day".`;
    } else {
      timelineSubtitle.textContent = `${totalScheduledAll} tasks time-blocked around ${activeAnchors.length} routine anchors.`;
    }

    const isToday = state.selectedDate === getTodayLocalDate();
    const now = new Date();
    const currentHour = now.getHours();
    const currentMinuteStr = `${String(currentHour).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;

    let emptyRunStart = null;
    let emptyRunEnd = null;

    const flushEmptyRun = () => {
      if (emptyRunStart === null) return;
      const hoursCount = emptyRunEnd - emptyRunStart + 1;
      const startLabel = `${String(emptyRunStart).padStart(2, '0')}:00`;
      const endLabel = `${String(emptyRunEnd + 1).padStart(2, '0')}:00`;
      const gapBar = document.createElement('div');
      gapBar.className = 'flex items-center justify-between border-t border-black/10 py-2 text-xs text-[#666666]';
      gapBar.innerHTML = `
        <span class="w-14 shrink-0 font-medium text-[#555555]">${startLabel}</span>
        <span class="flex-1 rounded-lg border border-dashed border-black/15 bg-[#f8f8f8] px-3 py-1.5 text-[#555555]">
          ${startLabel} – ${endLabel} • ${hoursCount}h free window
        </span>
      `;
      timelineScroll.appendChild(gapBar);
      emptyRunStart = null;
      emptyRunEnd = null;
    };

    for (let h = startHour; h <= endHour; h++) {
      const hourAnchors = activeAnchors.filter(a => a.startTime && isTimeInHour(a.startTime, h));
      const hourTasks = scheduledTasks.filter(t => isTimeInHour(t.scheduledStartTime, h));
      const hasCurrentTimeMarker = isToday && h === currentHour;
      const isEmptyHour = hourAnchors.length === 0 && hourTasks.length === 0 && !hasCurrentTimeMarker;

      if (state.compactEmptyHours && isEmptyHour) {
        if (emptyRunStart === null) emptyRunStart = h;
        emptyRunEnd = h;
        continue;
      }

      flushEmptyRun();

      const hourStr = `${String(h).padStart(2, '0')}:00`;
      const slotRow = document.createElement('div');
      slotRow.className = 'timeline-hour-slot';

      const label = document.createElement('div');
      label.className = 'hour-label';
      label.textContent = hourStr;

      const content = document.createElement('div');
      content.className = 'hour-content';

      if (hasCurrentTimeMarker) {
        const nowLine = document.createElement('div');
        nowLine.className = 'flex items-center gap-2 py-0.5';
        nowLine.innerHTML = `
          <span class="rounded-full bg-[#fa5d29] px-2 py-0.5 text-[10px] font-semibold text-white">NOW ${currentMinuteStr}</span>
          <div class="h-px flex-1 bg-[#fa5d29]/60"></div>
        `;
        content.appendChild(nowLine);
      }

      hourAnchors.forEach(a => {
        const aBlock = document.createElement('div');
        aBlock.className = 'task-block anchor';
        aBlock.innerHTML = `
          <div class="task-top">
            <span class="task-title text-[#14436a]">⚓ ${escapeHtml(a.name)}</span>
            <span class="badge bg-[#b4d7f8] text-[#14436a]">${a.flexible ? 'Flexible Routine' : 'Fixed Routine'}</span>
          </div>
          <div class="task-meta">
            <span>${escapeHtml(a.startTime)} - ${escapeHtml(a.endTime)}</span>
            <span>${a.flexible ? 'Adjustable' : 'Non-negotiable'}</span>
          </div>
        `;
        content.appendChild(aBlock);
      });

      hourTasks.forEach(t => {
        const tBlock = document.createElement('div');
        const isCompleted = t.status === 'COMPLETED';
        tBlock.className = `task-block ${isCompleted ? 'completed' : ''}`;

        const catClass = getCategoryBadgeClass(t.category);
        const energyBadge = getEnergyBadgeHtml(t.energyDemand);
        const priorityColor = t.priority === 'HIGH' ? 'text-[#c93e12]' : (t.priority === 'LOW' ? 'text-[#777777]' : 'text-[#444444]');
        const subs = t.subtasks || [];
        const subDone = subs.filter(s => s.done).length;

        tBlock.innerHTML = `
          <div class="task-top">
            <div class="flex min-w-0 items-center gap-2">
              <input type="checkbox" class="task-complete-check" data-id="${escapeHtml(t.id)}" ${isCompleted ? 'checked disabled' : ''}>
              <button type="button" class="edit-task-title-btn task-title truncate text-left hover:underline">${escapeHtml(t.title)}</button>
            </div>
            <div class="task-badges shrink-0">
              <span class="badge ${catClass}">${escapeHtml(t.category || 'DEEP_WORK')}</span>
              ${energyBadge}
              ${subs.length > 0 ? `<span class="badge bg-[#EDEDED] text-[#222222]">${subDone}/${subs.length} steps</span>` : ''}
              ${!isCompleted ? '<button type="button" class="edit-task-btn rounded bg-[#F8F8F8] px-2 py-0.5 text-[11px] font-semibold text-[#222222] transition hover:bg-[#EDEDED]" title="Edit task &amp; subtasks">✎ Edit</button>' : ''}
              ${!isCompleted ? '<button type="button" class="focus-task-btn rounded bg-[#EDEDED] px-2 py-0.5 text-[11px] font-semibold text-[#222222] transition hover:bg-[#222222] hover:text-white" title="Focus on task with Pomodoro">▶ Focus</button>' : ''}
              <button type="button" class="delete-task-btn rounded px-1.5 py-0.5 text-xs text-[#777777] transition hover:bg-[#ededed] hover:text-[#fa5d29]" title="Delete task" aria-label="Delete task">✕</button>
            </div>
          </div>
          <div class="task-meta">
            <span>${escapeHtml(t.scheduledStartTime)} - ${escapeHtml(t.scheduledEndTime || '--')} (${t.actualMinutes || t.estimatedMinutes}m)</span>
            <span class="font-medium ${priorityColor}">Priority: ${escapeHtml(t.priority || 'MEDIUM')}</span>
          </div>
          ${t.reasoning ? `<div class="ai-reasoning-tag"><span>🤖</span><span>${escapeHtml(t.reasoning)}</span></div>` : ''}
        `;

        const check = tBlock.querySelector('.task-complete-check');
        if (check && !isCompleted) {
          check.addEventListener('change', () => openFeedbackModal(t, check));
        }

        const editTitleBtn = tBlock.querySelector('.edit-task-title-btn');
        if (editTitleBtn) {
          editTitleBtn.addEventListener('click', () => openEditTaskModal(t));
        }

        const editBtn = tBlock.querySelector('.edit-task-btn');
        if (editBtn) {
          editBtn.addEventListener('click', () => openEditTaskModal(t));
        }

        const focusBtn = tBlock.querySelector('.focus-task-btn');
        if (focusBtn) {
          focusBtn.addEventListener('click', () => focusTaskInPomodoro(t.id));
        }

        const delBtn = tBlock.querySelector('.delete-task-btn');
        delBtn.addEventListener('click', () => handleDeleteTask(t.id));

        content.appendChild(tBlock);
      });

      slotRow.appendChild(label);
      slotRow.appendChild(content);
      timelineScroll.appendChild(slotRow);
    }

    flushEmptyRun();
  }

  function getEnergyBadgeHtml(demand) {
    if (demand === 'HIGH') {
      return '<span class="badge bg-[#ffc5b1] text-[#6d2007]">High energy</span>';
    }
    if (demand === 'LOW') {
      return '<span class="badge bg-[#aaeec4] text-[#0f4a27]">Low energy</span>';
    }
    return '<span class="badge bg-[#ededed] text-[#444444]">Balanced</span>';
  }

  function isTimeInHour(timeStr, hour) {
    if (!timeStr) return false;
    const h = parseInt(timeStr.split(':')[0], 10);
    return h === hour;
  }

  function getCategoryBadgeClass(cat) {
    switch (cat) {
      case 'DEEP_WORK': return 'badge-deep';
      case 'CREATIVE': return 'badge-creative';
      case 'ADMINISTRATIVE': return 'badge-admin';
      case 'HEALTH_FITNESS': return 'badge-health';
      case 'LEARNING': return 'badge-learning';
      case 'ERRAND': return 'badge-errand';
      default: return 'badge-deep';
    }
  }

  function renderCircadianChart() {
    circadianChart.innerHTML = '';
    if (!state.profile || !state.profile.hourlyProductivityScores) return;

    const scores = state.profile.hourlyProductivityScores;
    const peakHours = state.profile.peakCognitiveHours || [];
    const dipHours = state.profile.postLunchDipHours || [];

    for (let h = 0; h < 24; h++) {
      const score = scores[h] !== undefined ? scores[h] : 0.2;
      const pct = Math.max(10, Math.round(score * 100));

      const barWrap = document.createElement('div');
      barWrap.className = 'chart-bar-wrap';
      barWrap.title = `${String(h).padStart(2, '0')}:00 — Cognitive Energy: ${pct}%`;

      const bar = document.createElement('div');
      bar.className = 'chart-bar';
      if (peakHours.includes(h)) bar.classList.add('peak');
      if (dipHours.includes(h)) bar.classList.add('dip');
      bar.style.height = `${pct}%`;

      barWrap.appendChild(bar);

      if (h % 3 === 0) {
        const tick = document.createElement('div');
        tick.className = 'chart-hour-tick';
        tick.textContent = `${h}h`;
        barWrap.appendChild(tick);
      }

      circadianChart.appendChild(barWrap);
    }
  }

  function renderMultipliers() {
    multipliersList.innerHTML = '';
    if (!state.profile || !state.profile.categoryDurationMultipliers) return;

    const multipliers = state.profile.categoryDurationMultipliers;
    Object.keys(multipliers).forEach(cat => {
      const val = multipliers[cat];
      const diff = Math.round((val - 1.0) * 100);
      let diffLabel = 'On track (1.0x)';
      let diffClass = 'text-[#555555]';
      if (diff > 5) {
        diffLabel = `+${diff}% buffer (${val}x)`;
        diffClass = 'text-[#c93e12]';
      } else if (diff < -5) {
        diffLabel = `${diff}% faster (${val}x)`;
        diffClass = 'text-[#0f6b38]';
      }

      const item = document.createElement('div');
      item.className = 'flex items-center justify-between rounded-lg border border-black/10 bg-[#f8f8f8] px-3 py-2 text-xs';
      item.innerHTML = `
        <span class="font-medium text-[#222222]">${escapeHtml(cat)}</span>
        <span class="font-semibold ${diffClass}">${diffLabel}</span>
      `;
      multipliersList.appendChild(item);
    });
  }

  function renderHabitDrift() {
    if (state.habitDrift) {
      metricDriftPct.textContent = `${state.habitDrift.overallDriftPercentage || 0}%`;
      metricDriftPct.className = state.habitDrift.overallDriftPercentage > 25 ? 'metric-val warn' : 'metric-val good';
      metricAccuracyPct.textContent = `${state.habitDrift.durationAccuracyPercentage || 100}%`;
    }

    habitInsightsContainer.innerHTML = '';
    const seen = new Set();

    const addInsight = (text, variant, icon) => {
      if (!text || seen.has(text)) return;
      seen.add(text);
      const item = document.createElement('div');
      item.className = `insight-item ${variant}`;
      item.innerHTML = `<span>${icon}</span><span>${escapeHtml(text)}</span>`;
      habitInsightsContainer.appendChild(item);
    };

    if (state.habitDrift) {
      (state.habitDrift.detectedDrifts || []).forEach(d => addInsight(d, 'warn', '⚠️'));
      (state.habitDrift.actionableRecommendations || []).forEach(r => addInsight(r, 'info', '💡'));
      (state.habitDrift.strengthHabits || []).forEach(s => addInsight(s, 'success', '🌟'));
    }

    if (state.profile && state.profile.learnedInsights) {
      state.profile.learnedInsights.forEach(i => addInsight(i, 'info', '🧠'));
    }

    if (habitInsightsContainer.children.length === 0) {
      habitInsightsContainer.innerHTML = `
        <div class="insight-item md:col-span-2">
          <span>✨</span>
          <span class="text-[#555555]">Complete scheduled tasks and submit timing feedback to unlock personalized circadian and habit drift insights.</span>
        </div>
      `;
    }
  }

  async function handleSmartSchedule() {
    smartScheduleBtn.disabled = true;
    smartScheduleBtn.innerHTML = '<span>⏳</span> Optimizing...';

    try {
      const bufferMinutes = state.profile && state.profile.defaultBufferMinutes !== undefined
        ? state.profile.defaultBufferMinutes
        : 15;

      const res = await apiFetch('/api/tasks/schedule', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          date: state.selectedDate,
          bufferMinutes,
          energyAware: true,
          autoExtendDuration: true
        })
      });

      const plan = await res.json();
      state.tasks = plan.scheduledTasks || [];
      renderTimeline();

      if (plan.overallEnergyAlignmentScore !== undefined) {
        overallAlignmentBadge.textContent = `Circadian alignment: ${plan.overallEnergyAlignmentScore}%`;
      }

      const engineName = plan.engineUsed || 'AI Engine';
      showToast(`Schedule generated by ${engineName}!`);
    } catch (err) {
      console.error('Schedule error', err);
      showToast('Failed to schedule tasks.');
    } finally {
      smartScheduleBtn.disabled = false;
      smartScheduleBtn.innerHTML = '<span>✨</span> Smart Schedule Day';
    }
  }

  async function handleCreateTask(e) {
    e.preventDefault();
    const title = document.getElementById('task-title').value.trim();
    const category = document.getElementById('task-category').value;
    const estimatedMinutes = parseInt(document.getElementById('task-est-mins').value, 10);
    const priority = document.getElementById('task-priority').value;
    const energyDemand = document.getElementById('task-energy').value;

    if (!title) return;

    try {
      const res = await apiFetch('/api/tasks', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          title,
          category,
          estimatedMinutes,
          priority,
          energyDemand,
          scheduledDate: state.selectedDate
        })
      });

      const savedTask = await res.json();
      state.tasks.push(savedTask);
      renderTimeline();
      document.getElementById('task-title').value = '';
      showToast('Task added to Unscheduled Queue. Click "Smart Schedule Day" to place it.');
    } catch (err) {
      console.error('Failed to create task', err);
    }
  }

  async function handleDeleteTask(taskId) {
    try {
      const res = await apiFetch(`/api/tasks/${taskId}`, { method: 'DELETE' });
      if (res.ok) {
        state.tasks = state.tasks.filter(t => t.id !== taskId);
        renderTimeline();
        await loadHabitDrift();
        showToast('Task removed.');
      }
    } catch (err) {
      console.error('Failed to delete task', err);
    }
  }

  async function handleCreateAnchor(e) {
    e.preventDefault();
    const name = document.getElementById('anchor-name').value.trim();
    const startTime = document.getElementById('anchor-start').value;
    const endTime = document.getElementById('anchor-end').value;
    const category = document.getElementById('anchor-category').value;
    const flexible = document.getElementById('anchor-flexible').checked;

    if (!name || !startTime || !endTime) return;
    if (endTime <= startTime) {
      showToast('Anchor end time must be after start time.');
      return;
    }

    try {
      const res = await apiFetch('/api/routine/anchors', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ name, startTime, endTime, category, flexible })
      });

      if (res.ok) {
        customAnchorForm.classList.add('hidden');
        customAnchorForm.reset();
        await loadAnchors();
        renderTimeline();
        showToast(`Added routine anchor "${name}".`);
      }
    } catch (err) {
      console.error('Failed to save anchor', err);
    }
  }

  async function handleDeleteAnchor(anchorId) {
    try {
      const res = await apiFetch(`/api/routine/anchors/${anchorId}`, { method: 'DELETE' });
      if (res.ok) {
        state.anchors = state.anchors.filter(a => a.id !== anchorId);
        renderAnchors();
        renderTimeline();
        showToast('Routine anchor removed.');
      }
    } catch (err) {
      console.error('Failed to delete anchor', err);
    }
  }

  function openFeedbackModal(task, checkboxEl) {
    state.activeFeedbackTaskId = task.id;
    state.activeFeedbackCheckbox = checkboxEl;
    state.selectedFeedbackRating = 'JUST_RIGHT';

    const focusedMins = Math.round((state.pomodoro.taskFocusSeconds[task.id] || 0) / 60);
    modalTaskTitle.textContent = `Task: ${task.title}`;
    modalActualMinutes.value = focusedMins >= 5 ? focusedMins : (task.estimatedMinutes || 45);
    modalNotes.value = focusedMins >= 5 ? `Logged via Pomodoro (${focusedMins}m focus)` : '';
    feedbackOptionBtns.forEach(btn => {
      const isSelected = btn.getAttribute('data-rating') === 'JUST_RIGHT';
      btn.classList.toggle('active', isSelected);
      btn.setAttribute('aria-pressed', String(isSelected));
    });

    feedbackModal.classList.add('active');
  }

  function cancelFeedbackModal() {
    if (state.activeFeedbackCheckbox) {
      state.activeFeedbackCheckbox.checked = false;
    }
    state.activeFeedbackTaskId = null;
    state.activeFeedbackCheckbox = null;
    feedbackModal.classList.remove('active');
  }

  async function handleSaveFeedback() {
    if (!state.activeFeedbackTaskId) return;

    const actualMinutes = parseInt(modalActualMinutes.value, 10);
    const notes = modalNotes.value.trim();

    try {
      const res = await apiFetch('/api/tasks/feedback', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          taskId: state.activeFeedbackTaskId,
          actualMinutes,
          feedbackRating: state.selectedFeedbackRating,
          notes
        })
      });

      const updatedTask = await res.json();
      state.activeFeedbackTaskId = null;
      state.activeFeedbackCheckbox = null;
      feedbackModal.classList.remove('active');

      const idx = state.tasks.findIndex(t => t.id === updatedTask.id);
      if (idx !== -1) state.tasks[idx] = updatedTask;

      if (state.pomodoro.linkedTaskId === updatedTask.id) {
        state.pomodoro.linkedTaskId = '';
        savePomodoroState();
      }

      renderTimeline();
      await Promise.all([loadProfile(), loadHabitDrift()]);
      showToast('AI profile updated with your completion feedback!');
    } catch (err) {
      console.error('Failed to save feedback', err);
    }
  }

  function openSettingsModal() {
    if (state.profile) {
      settingWakeTime.value = state.profile.wakeTime || '07:00';
      settingSleepTime.value = state.profile.sleepTime || '23:00';
      settingChronotype.value = state.profile.chronotype || 'Morning Lark';
      settingBufferMins.value = state.profile.defaultBufferMinutes ?? 15;
    }
    if (state.aiStatus) {
      settingOllamaModel.value = state.aiStatus.activeModel || 'llama3.2';
      settingOllamaUrl.value = state.aiStatus.ollamaUrl || 'http://localhost:11434';
    }
    settingsModal.classList.add('active');
  }

  async function handleSaveSettings(e) {
    e.preventDefault();
    try {
      await Promise.all([
        apiFetch('/api/routine/profile', {
          method: 'PUT',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            wakeTime: settingWakeTime.value,
            sleepTime: settingSleepTime.value,
            chronotype: settingChronotype.value,
            defaultBufferMinutes: parseInt(settingBufferMins.value, 10)
          })
        }),
        apiFetch('/api/ai/config', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            model: settingOllamaModel.value.trim(),
            url: settingOllamaUrl.value.trim()
          })
        })
      ]);

      settingsModal.classList.remove('active');
      await Promise.all([checkAiStatus(), loadProfile()]);
      renderTimeline();
      showToast('Profile and AI settings saved!');
    } catch (err) {
      console.error('Failed to save settings', err);
      showToast('Failed to save settings.');
    }
  }

  async function handleRoutineUpload() {
    const content = routineUploadText.value.trim();
    if (!content) {
      showToast('Please drop a routine file or paste CSV/JSON/ICS/notes first.');
      return;
    }

    submitRoutineUploadBtn.disabled = true;
    submitRoutineUploadBtn.innerHTML = '<span>⏳</span> Analyzing routine...';

    try {
      const res = await apiFetch('/api/routine/upload', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          format: state.uploadedFormatHint || 'AUTO',
          content,
          autoApplyToProfile: true
        })
      });

      const result = await res.json();
      showToast(`Routine parsed by ${result.engineUsed}! Extracted ${result.extractedAnchors.length} anchors.`);

      await Promise.all([loadAnchors(), loadProfile(), loadHabitDrift()]);
      renderTimeline();
    } catch (err) {
      console.error('Upload routine error', err);
      showToast('Failed to parse routine.');
    } finally {
      submitRoutineUploadBtn.disabled = false;
      submitRoutineUploadBtn.innerHTML = '🧠 Analyze & Learn Routine';
    }
  }

  // ==================== POMODORO FOCUS TIMER ====================

  const POMO_RING_CIRCUMFERENCE = 2 * Math.PI * 42;

  function getPomodoroStorageKey() {
    const username = state.currentUser ? state.currentUser.username : 'guest';
    return `pulsesched_pomo_${username}_${getTodayLocalDate()}`;
  }

  function savePomodoroState() {
    if (!state.currentUser) return;
    try {
      const p = state.pomodoro;
      localStorage.setItem(getPomodoroStorageKey(), JSON.stringify({
        mode: p.mode,
        status: p.status,
        durations: p.durations,
        remainingSeconds: p.remainingSeconds,
        totalPhaseSeconds: p.totalPhaseSeconds,
        recordedPhaseSeconds: p.recordedPhaseSeconds,
        endTimestampMs: p.endTimestampMs,
        soundEnabled: p.soundEnabled,
        linkedTaskId: p.linkedTaskId,
        sessionsToday: p.sessionsToday,
        focusSecondsToday: p.focusSecondsToday,
        taskFocusSeconds: p.taskFocusSeconds,
        cycleNumber: p.cycleNumber
      }));
    } catch (err) {
      console.warn('Could not save Pomodoro state', err);
    }
  }

  function restorePomodoroState() {
    stopPomodoroInterval();
    const p = state.pomodoro;
    // Reset defaults first cleanly before restoring per-user storage
    p.mode = 'FOCUS';
    p.status = 'IDLE';
    p.durations = { FOCUS: 25 * 60, SHORT_BREAK: 5 * 60, LONG_BREAK: 15 * 60 };
    p.remainingSeconds = p.durations.FOCUS;
    p.totalPhaseSeconds = p.durations.FOCUS;
    p.recordedPhaseSeconds = 0;
    p.endTimestampMs = null;
    p.linkedTaskId = '';
    p.sessionsToday = 0;
    p.focusSecondsToday = 0;
    p.taskFocusSeconds = {};
    p.cycleNumber = 1;

    try {
      const raw = localStorage.getItem(getPomodoroStorageKey());
      if (raw) {
        const saved = JSON.parse(raw);
        if (saved.durations) p.durations = { ...p.durations, ...saved.durations };
        if (saved.mode && p.durations[saved.mode]) p.mode = saved.mode;
        p.totalPhaseSeconds = saved.totalPhaseSeconds || p.durations[p.mode];
        p.remainingSeconds = typeof saved.remainingSeconds === 'number' ? saved.remainingSeconds : p.totalPhaseSeconds;
        p.recordedPhaseSeconds = saved.recordedPhaseSeconds || 0;
        p.soundEnabled = saved.soundEnabled !== false;
        p.linkedTaskId = saved.linkedTaskId || '';
        p.sessionsToday = saved.sessionsToday || 0;
        p.focusSecondsToday = saved.focusSecondsToday || 0;
        p.taskFocusSeconds = saved.taskFocusSeconds || {};
        p.cycleNumber = saved.cycleNumber || 1;
        p.status = saved.status || 'IDLE';
        p.endTimestampMs = saved.endTimestampMs || null;
      }
    } catch (err) {
      console.warn('Could not restore Pomodoro state', err);
    }

    syncPomodoroTaskSelect();
    if (p.status === 'RUNNING' && p.endTimestampMs) {
      const remMs = p.endTimestampMs - Date.now();
      if (remMs <= 0) {
        p.remainingSeconds = 0;
        completePomodoroPhase(true);
        return;
      }
      startPomodoroInterval();
    }
    renderPomodoro();
  }

  function syncPomodoroTaskSelect() {
    if (!pomodoroTaskSelect) return;
    const activeTasks = (state.tasks || []).filter(t => t.status !== 'COMPLETED');
    const prevValue = state.pomodoro.linkedTaskId;

    pomodoroTaskSelect.innerHTML = '<option value="">Free focus (no linked task)</option>';
    activeTasks.forEach(t => {
      const opt = document.createElement('option');
      opt.value = t.id;
      const timeTag = t.scheduledStartTime ? `${t.scheduledStartTime} • ` : '';
      const focusedMins = Math.floor((state.pomodoro.taskFocusSeconds[t.id] || 0) / 60);
      const focusTag = focusedMins > 0 ? ` (${focusedMins}m focused)` : '';
      opt.textContent = `${timeTag}${t.title} (${t.estimatedMinutes}m)${focusTag}`;
      pomodoroTaskSelect.appendChild(opt);
    });

    if (prevValue && activeTasks.some(t => t.id === prevValue)) {
      pomodoroTaskSelect.value = prevValue;
    } else {
      state.pomodoro.linkedTaskId = '';
      pomodoroTaskSelect.value = '';
    }
    renderPomodoro();
  }

  function focusTaskInPomodoro(taskId) {
    const task = (state.tasks || []).find(t => t.id === taskId);
    if (!task) return;
    setPomodoroMode('FOCUS', true);
    state.pomodoro.linkedTaskId = taskId;
    if (pomodoroTaskSelect) pomodoroTaskSelect.value = taskId;
    startPomodoro();
    const pomoTile = document.getElementById('pomodoro-tile');
    if (pomoTile) pomoTile.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    showToast(`Pomodoro linked to "${task.title}"`);
  }

  function setPomodoroMode(mode, forceReset = false) {
    const p = state.pomodoro;
    if (!p.durations[mode]) return;
    if (!forceReset && p.mode === mode) return;
    stopPomodoroInterval();
    p.mode = mode;
    p.status = 'IDLE';
    p.totalPhaseSeconds = p.durations[mode];
    p.remainingSeconds = p.totalPhaseSeconds;
    p.recordedPhaseSeconds = 0;
    p.endTimestampMs = null;
    savePomodoroState();
    renderPomodoro();
  }

  function applyPomodoroPreset(focusMins, shortMins, longMins) {
    const p = state.pomodoro;
    p.durations = {
      FOCUS: focusMins * 60,
      SHORT_BREAK: shortMins * 60,
      LONG_BREAK: longMins * 60
    };
    setPomodoroMode('FOCUS', true);
    showToast(`Pomodoro preset updated (${focusMins}/${shortMins}/${longMins}m).`);
  }

  function adjustPomodoroMinutes(deltaMins) {
    const p = state.pomodoro;
    const minSecs = 60;
    const maxSecs = 120 * 60;
    const deltaSecs = deltaMins * 60;

    if (p.status === 'IDLE') {
      const next = Math.max(minSecs, Math.min(maxSecs, p.durations[p.mode] + deltaSecs));
      p.durations[p.mode] = next;
      p.totalPhaseSeconds = next;
      p.remainingSeconds = next;
    } else {
      const nextRem = Math.max(minSecs, Math.min(maxSecs, p.remainingSeconds + deltaSecs));
      p.remainingSeconds = nextRem;
      p.totalPhaseSeconds = Math.max(p.totalPhaseSeconds, nextRem + p.recordedPhaseSeconds);
      if (p.status === 'RUNNING') {
        p.endTimestampMs = Date.now() + nextRem * 1000;
      }
    }
    savePomodoroState();
    renderPomodoro();
  }

  function togglePomodoro() {
    if (state.pomodoro.status === 'RUNNING') {
      pausePomodoro();
    } else {
      startPomodoro();
    }
  }

  function startPomodoro() {
    const p = state.pomodoro;
    if (p.remainingSeconds <= 0) {
      p.remainingSeconds = p.durations[p.mode];
      p.totalPhaseSeconds = p.remainingSeconds;
      p.recordedPhaseSeconds = 0;
    }
    try {
      if ('Notification' in window && Notification.permission === 'default') {
        Notification.requestPermission().catch(() => {});
      }
    } catch (ignored) {}
    p.status = 'RUNNING';
    p.endTimestampMs = Date.now() + p.remainingSeconds * 1000;
    startPomodoroInterval();
    savePomodoroState();
    renderPomodoro();
  }

  function pausePomodoro() {
    const p = state.pomodoro;
    if (p.status !== 'RUNNING') return;
    recordElapsedFocusSeconds();
    stopPomodoroInterval();
    p.status = 'PAUSED';
    p.endTimestampMs = null;
    savePomodoroState();
    renderPomodoro();
  }

  function resetPomodoro() {
    const p = state.pomodoro;
    stopPomodoroInterval();
    p.status = 'IDLE';
    p.endTimestampMs = null;
    p.totalPhaseSeconds = p.durations[p.mode];
    p.remainingSeconds = p.totalPhaseSeconds;
    p.recordedPhaseSeconds = 0;
    savePomodoroState();
    renderPomodoro();
  }

  function skipPomodoroPhase() {
    const p = state.pomodoro;
    if (p.status === 'RUNNING') {
      recordElapsedFocusSeconds();
    }
    stopPomodoroInterval();
    advancePomodoroPhase(false);
  }

  function togglePomodoroSound() {
    state.pomodoro.soundEnabled = !state.pomodoro.soundEnabled;
    savePomodoroState();
    renderPomodoro();
  }

  function startPomodoroInterval() {
    stopPomodoroInterval();
    state.pomodoro.intervalId = setInterval(tickPomodoro, 250);
  }

  function stopPomodoroInterval() {
    if (state.pomodoro.intervalId) {
      clearInterval(state.pomodoro.intervalId);
      state.pomodoro.intervalId = null;
    }
  }

  function recordElapsedFocusSeconds() {
    const p = state.pomodoro;
    const elapsedTotal = Math.max(0, p.totalPhaseSeconds - p.remainingSeconds);
    const delta = Math.max(0, elapsedTotal - p.recordedPhaseSeconds);
    if (delta > 0) {
      p.recordedPhaseSeconds = elapsedTotal;
      if (p.mode === 'FOCUS') {
        p.focusSecondsToday += delta;
        if (p.linkedTaskId) {
          p.taskFocusSeconds[p.linkedTaskId] = (p.taskFocusSeconds[p.linkedTaskId] || 0) + delta;
        }
      }
    }
  }

  function tickPomodoro() {
    const p = state.pomodoro;
    if (p.status !== 'RUNNING' || !p.endTimestampMs) return;

    const remainingMs = Math.max(0, p.endTimestampMs - Date.now());
    const nextSeconds = Math.ceil(remainingMs / 1000);
    if (nextSeconds !== p.remainingSeconds) {
      p.remainingSeconds = nextSeconds;
      recordElapsedFocusSeconds();
      renderPomodoro();
      if (p.remainingSeconds % 5 === 0) {
        savePomodoroState();
      }
    }

    if (remainingMs <= 0) {
      completePomodoroPhase(false);
    }
  }

  function completePomodoroPhase(fromRestore) {
    const p = state.pomodoro;
    stopPomodoroInterval();
    p.remainingSeconds = 0;
    recordElapsedFocusSeconds();

    if (p.soundEnabled && !fromRestore) {
      playPomodoroChime(p.mode !== 'FOCUS');
    }

    advancePomodoroPhase(true, fromRestore);
  }

  function advancePomodoroPhase(completedFullPhase, fromRestore = false) {
    const p = state.pomodoro;
    const finishedMode = p.mode;
    const completedMins = Math.max(1, Math.round(p.totalPhaseSeconds / 60));
    const prevLinkedId = p.linkedTaskId;

    if (finishedMode === 'FOCUS') {
      if (completedFullPhase) {
        p.sessionsToday += 1;
        showToast('Focus interval complete! Time for a short recharge.');
        if (!fromRestore) {
          persistPomodoroToBackend(completedMins, prevLinkedId);
          notifyDesktop('Focus interval complete!', `Logged ${completedMins}m to your productivity history.`);
        }
      }
      if (p.cycleNumber >= 4) {
        p.mode = 'LONG_BREAK';
        p.cycleNumber = 1;
      } else {
        p.mode = 'SHORT_BREAK';
        p.cycleNumber += 1;
      }
    } else {
      if (completedFullPhase) {
        showToast('Break complete! Ready for the next focus block.');
        if (!fromRestore) {
          notifyDesktop('Break complete!', 'Ready for your next PulseSched focus interval.');
        }
      }
      p.mode = 'FOCUS';
    }

    p.status = 'IDLE';
    p.endTimestampMs = null;
    p.totalPhaseSeconds = p.durations[p.mode];
    p.remainingSeconds = p.totalPhaseSeconds;
    p.recordedPhaseSeconds = 0;
    savePomodoroState();
    syncPomodoroTaskSelect();
    renderPomodoro();
  }

  function completeLinkedPomodoroTask() {
    const taskId = state.pomodoro.linkedTaskId;
    if (!taskId) return;
    const task = (state.tasks || []).find(t => t.id === taskId);
    if (!task) return;
    if (state.pomodoro.status === 'RUNNING') {
      pausePomodoro();
    }
    const checkboxEl = document.querySelector(`.task-complete-check[data-id="${CSS.escape(task.id)}"]`);
    openFeedbackModal(task, checkboxEl);
  }

  function playPomodoroChime(isBreakFinished) {
    try {
      const AudioCtx = window.AudioContext || window.webkitAudioContext;
      if (!AudioCtx) return;
      const ctx = new AudioCtx();
      const notes = isBreakFinished ? [523.25, 659.25] : [659.25, 783.99, 1046.5];
      notes.forEach((freq, idx) => {
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = 'sine';
        osc.frequency.value = freq;
        const start = ctx.currentTime + idx * 0.14;
        gain.gain.setValueAtTime(0.001, start);
        gain.gain.exponentialRampToValueAtTime(0.14, start + 0.03);
        gain.gain.exponentialRampToValueAtTime(0.001, start + 0.45);
        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.start(start);
        osc.stop(start + 0.46);
      });
    } catch (err) {
      // Ignore Web Audio autoplay blocks in background tabs
    }
  }

  function renderPomodoro() {
    if (!pomodoroDisplay) return;
    const p = state.pomodoro;
    const mins = String(Math.floor(p.remainingSeconds / 60)).padStart(2, '0');
    const secs = String(p.remainingSeconds % 60).padStart(2, '0');
    const timeText = `${mins}:${secs}`;
    pomodoroDisplay.textContent = timeText;

    // SVG ring progress + semantic Awwwards stroke colors
    const progress = p.totalPhaseSeconds > 0 ? Math.max(0, Math.min(1, p.remainingSeconds / p.totalPhaseSeconds)) : 1;
    const offset = POMO_RING_CIRCUMFERENCE * (1 - progress);
    pomodoroRingProgress.style.strokeDashoffset = String(offset);
    pomodoroRingProgress.style.stroke = p.mode === 'FOCUS' ? '#FA5D29' : (p.mode === 'SHORT_BREAK' ? '#16A34A' : '#2563EB');

    // Mode tabs
    pomodoroModeBtns.forEach(btn => {
      const isMode = btn.getAttribute('data-mode') === p.mode;
      btn.classList.toggle('active', isMode);
      btn.setAttribute('aria-selected', String(isMode));
    });

    // Status pill & ring caption
    pomodoroCycleCount.textContent = `${p.cycleNumber} / 4`;
    if (p.status === 'RUNNING') {
      pomodoroStatusBadge.textContent = p.mode === 'FOCUS' ? 'Focusing' : 'On break';
      pomodoroStatusBadge.className = p.mode === 'FOCUS'
        ? 'badge bg-[#FFC5B1] text-[#222222]'
        : (p.mode === 'SHORT_BREAK' ? 'badge badge-health' : 'badge badge-admin');
      pomodoroToggleBtn.innerHTML = '<span>⏸</span><span>Pause</span>';
      document.title = `${timeText} • ${p.mode === 'FOCUS' ? 'Focus' : 'Break'} — PulseSched`;
    } else if (p.status === 'PAUSED') {
      pomodoroStatusBadge.textContent = 'Paused';
      pomodoroStatusBadge.className = 'badge badge-learning';
      pomodoroToggleBtn.innerHTML = '<span>▶</span><span>Resume</span>';
      document.title = p.baseDocTitle;
    } else {
      pomodoroStatusBadge.textContent = 'Ready';
      pomodoroStatusBadge.className = 'badge';
      const label = p.mode === 'FOCUS' ? 'Start focus' : 'Start break';
      pomodoroToggleBtn.innerHTML = `<span>▶</span><span>${label}</span>`;
      document.title = p.baseDocTitle;
    }

    // Linked task caption & action
    const linkedTask = p.linkedTaskId ? (state.tasks || []).find(t => t.id === p.linkedTaskId) : null;
    const phaseLabel = p.mode === 'FOCUS' ? 'deep focus' : (p.mode === 'SHORT_BREAK' ? 'short break' : 'long break');
    const phaseMins = Math.round(p.durations[p.mode] / 60);
    if (linkedTask) {
      pomodoroModeCaption.textContent = `${phaseMins}m ${phaseLabel} • ${linkedTask.title}`;
      pomodoroCompleteTaskBtn.classList.remove('hidden');
    } else {
      pomodoroModeCaption.textContent = `${phaseMins}m ${phaseLabel} • Free focus`;
      pomodoroCompleteTaskBtn.classList.add('hidden');
    }

    // Sound & stats footer
    pomodoroSoundBtn.textContent = p.soundEnabled ? '🔔 On' : '🔕 Off';
    pomodoroSoundBtn.setAttribute('aria-pressed', String(p.soundEnabled));
    const totalFocusMins = Math.floor(p.focusSecondsToday / 60);
    pomodoroSummarySessions.innerHTML = `Sessions today: <strong class="text-[#222222]">${p.sessionsToday}</strong>`;
    pomodoroSummaryMinutes.innerHTML = `Focused: <strong class="text-[#222222]">${totalFocusMins}m</strong>`;
  }

  // ==================== PULSESCHED AI COPILOT ====================

  const DEFAULT_COPILOT_GREETING = 'Ask me to <strong class="font-semibold">add a task</strong> (e.g. <em>&ldquo;Add prepare presentation 60m high priority&rdquo;</em>), <strong class="font-semibold">reschedule</strong> your day, <strong class="font-semibold">move</strong> a task to a time, or use the <strong class="font-semibold">mic</strong> for voice input.';

  function toggleCopilotPopover(open) {
    if (!aiCopilotPopover || !aiCopilotFab) return;
    const shouldOpen = Boolean(open);
    aiCopilotPopover.classList.toggle('hidden', !shouldOpen);
    aiCopilotFab.setAttribute('aria-expanded', String(shouldOpen));
    aiCopilotFab.title = shouldOpen ? 'Minimize PulseSched AI Copilot' : 'Open PulseSched AI Copilot';
    if (aiFabIconOpen && aiFabIconClose) {
      aiFabIconOpen.classList.toggle('hidden', shouldOpen);
      aiFabIconClose.classList.toggle('hidden', !shouldOpen);
    }
    if (shouldOpen && aiChatInput) {
      setTimeout(() => aiChatInput.focus(), 50);
      if (aiChatThread) aiChatThread.scrollTop = aiChatThread.scrollHeight;
    } else {
      stopCopilotVoice();
    }
  }

  function setVoiceUiState(listening, statusMessage) {
    copilotListening = listening;
    if (aiVoiceBtn) {
      aiVoiceBtn.setAttribute('aria-pressed', String(listening));
      aiVoiceBtn.classList.toggle('bg-[#FA5D29]', listening);
      aiVoiceBtn.classList.toggle('border-[#FA5D29]', listening);
      aiVoiceBtn.classList.toggle('text-white', listening);
      aiVoiceBtn.classList.toggle('bg-[#F8F8F8]', !listening);
      aiVoiceBtn.classList.toggle('border-[#DCDCDC]', !listening);
      aiVoiceBtn.classList.toggle('text-[#222222]', !listening);
      aiVoiceBtn.title = listening ? 'Stop voice input' : 'Voice input (Speech-to-Text)';
    }
    if (aiVoiceStatus) {
      aiVoiceStatus.classList.toggle('hidden', !listening);
      aiVoiceStatus.classList.toggle('flex', listening);
    }
    if (aiVoiceStatusText && statusMessage) {
      aiVoiceStatusText.textContent = statusMessage;
    }
  }

  function stopCopilotVoice() {
    if (copilotRecognition && copilotListening) {
      try {
        copilotRecognition.stop();
      } catch (err) {
        // ignore stop errors when already inactive
      }
    }
    setVoiceUiState(false, 'Listening — speak your task or schedule command...');
  }

  function toggleCopilotVoice() {
    if (copilotListening) {
      stopCopilotVoice();
      return;
    }

    const SpeechRecognitionCtor = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SpeechRecognitionCtor) {
      showToast('Voice input requires Chrome, Safari, or Edge speech recognition support.');
      if (aiChatInput) aiChatInput.focus();
      return;
    }

    if (!copilotRecognition) {
      copilotRecognition = new SpeechRecognitionCtor();
      copilotRecognition.continuous = false;
      copilotRecognition.interimResults = true;
      copilotRecognition.lang = navigator.language || 'en-US';

      let finalTranscript = '';

      copilotRecognition.onstart = () => {
        finalTranscript = '';
        setVoiceUiState(true, 'Listening — speak your task or schedule command...');
      };

      copilotRecognition.onresult = (event) => {
        let interim = '';
        for (let i = event.resultIndex; i < event.results.length; i++) {
          const piece = event.results[i][0].transcript;
          if (event.results[i].isFinal) {
            finalTranscript += piece;
          } else {
            interim += piece;
          }
        }
        const liveText = (finalTranscript || interim).trim();
        if (liveText && aiChatInput) {
          aiChatInput.value = liveText;
        }
        if (interim && aiVoiceStatusText) {
          aiVoiceStatusText.textContent = `Heard: "${interim.trim()}"`;
        }
      };

      copilotRecognition.onerror = (event) => {
        setVoiceUiState(false);
        if (event.error === 'not-allowed' || event.error === 'service-not-allowed') {
          showToast('Microphone access was blocked. Allow microphone permission to use voice input.');
        } else if (event.error === 'no-speech') {
          showToast('No speech detected. Try tapping the mic again.');
        } else if (event.error !== 'aborted') {
          showToast(`Voice input error: ${event.error}`);
        }
      };

      copilotRecognition.onend = () => {
        const spoken = (finalTranscript || (aiChatInput ? aiChatInput.value : '')).trim();
        const wasListening = copilotListening;
        setVoiceUiState(false);
        if (wasListening && spoken) {
          if (aiChatInput) aiChatInput.value = '';
          sendCopilotPrompt(spoken);
        }
      };
    }

    try {
      copilotRecognition.start();
    } catch (err) {
      setVoiceUiState(false);
      showToast('Microphone is already busy — try again in a moment.');
    }
  }

  function resetAiCopilotThread() {
    if (!aiChatThread) return;
    aiChatThread.innerHTML = `<div class="rounded-r-lg border-l-2 border-[#FA5D29] bg-white px-3 py-2 text-[#222222] shadow-sm">${DEFAULT_COPILOT_GREETING}</div>`;
  }

  function appendCopilotBubble(role, htmlContent) {
    if (!aiChatThread) return null;
    const bubble = document.createElement('div');
    if (role === 'user') {
      bubble.className = 'self-end max-w-[88%] rounded-lg bg-[#222222] px-3 py-2 font-medium text-white shadow-sm';
      bubble.textContent = htmlContent;
    } else {
      bubble.className = 'rounded-r-lg border-l-2 border-[#FA5D29] bg-white px-3 py-2 text-[#222222] shadow-sm';
      bubble.innerHTML = htmlContent;
    }
    aiChatThread.appendChild(bubble);
    aiChatThread.scrollTop = aiChatThread.scrollHeight;
    return bubble;
  }

  function formatCopilotReply(rawText) {
    return escapeHtml(rawText || '')
      .replace(/\*\*(.+?)\*\*/g, '<strong class="font-semibold text-[#222222]">$1</strong>')
      .replace(/\n/g, '<br>');
  }

  async function sendCopilotPrompt(message) {
    if (!message || !aiChatThread) return;
    appendCopilotBubble('user', message);
    const thinkingBubble = appendCopilotBubble('assistant', '<span class="text-[#666666]">Thinking &amp; analyzing your day...</span>');

    aiChatSendBtn.disabled = true;
    try {
      const res = await apiFetch('/api/ai/chat', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          message,
          date: state.selectedDate,
          history: state.copilotHistory.slice(-6)
        })
      });

      const data = await res.json();
      const replyText = data.reply || 'Done.';
      if (thinkingBubble) {
        thinkingBubble.innerHTML = formatCopilotReply(replyText);
      }

      state.copilotHistory.push({ role: 'user', text: message });
      state.copilotHistory.push({ role: 'assistant', text: replyText });
      if (state.copilotHistory.length > 10) {
        state.copilotHistory = state.copilotHistory.slice(-10);
      }

      if (aiCopilotUndoBtn) {
        aiCopilotUndoBtn.classList.toggle('hidden', !data.undoAvailable);
      }

      if (data.schedulePlan && data.schedulePlan.overallEnergyAlignmentScore !== undefined) {
        overallAlignmentBadge.textContent = `Circadian alignment: ${data.schedulePlan.overallEnergyAlignmentScore}%`;
      }

      if (data.tasksUpdated) {
        await Promise.all([loadTasks(), loadProfile(), loadHabitDrift()]);
        renderHabitDrift();
        if (state.activeView === 'analytics') await loadWeeklyAnalytics();
      }
    } catch (err) {
      console.error('Copilot chat error', err);
      if (thinkingBubble) {
        thinkingBubble.innerHTML = '<span class="text-[#c93e12]">Could not complete that request right now.</span>';
      }
    } finally {
      aiChatSendBtn.disabled = false;
      aiChatThread.scrollTop = aiChatThread.scrollHeight;
    }
  }

  async function handleCopilotUndo() {
    if (!aiCopilotUndoBtn) return;
    aiCopilotUndoBtn.disabled = true;
    try {
      const res = await apiFetch('/api/ai/undo', { method: 'POST' });
      const data = await res.json();
      appendCopilotBubble('assistant', formatCopilotReply(data.reply || 'Undone.'));
      aiCopilotUndoBtn.classList.toggle('hidden', !data.undoAvailable);
      if (data.tasksUpdated) {
        await Promise.all([loadTasks(), loadProfile(), loadHabitDrift()]);
        renderHabitDrift();
        if (state.activeView === 'analytics') await loadWeeklyAnalytics();
      }
      showToast('Reverted last AI action.');
    } catch (err) {
      console.error('Failed to undo copilot action', err);
      showToast('Could not undo last action.');
    } finally {
      aiCopilotUndoBtn.disabled = false;
    }
  }

  // ==================== OVERFLOW ROLLOVER, EDIT MODAL & WEEKLY ANALYTICS ====================

  async function persistPomodoroToBackend(minutes, taskId) {
    try {
      await apiFetch('/api/tasks/pomodoro', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          date: state.selectedDate,
          taskId: taskId || null,
          minutes
        })
      });
      if (state.activeView === 'analytics') {
        await loadWeeklyAnalytics();
      }
    } catch (err) {
      console.warn('Could not sync Pomodoro minutes to SQLite', err);
    }
  }

  function notifyDesktop(title, body) {
    try {
      if ('Notification' in window && Notification.permission === 'granted') {
        new Notification(title, { body });
      }
    } catch (ignored) {}
  }

  async function handleRolloverOverflow() {
    try {
      const res = await apiFetch(`/api/tasks/rollover?date=${state.selectedDate}`, { method: 'POST' });
      const data = await res.json();
      if (data.movedCount > 0) {
        await Promise.all([loadTasks(), loadHabitDrift()]);
        showToast(`Moved ${data.movedCount} overflow task(s) to ${data.targetDate}.`);
      } else {
        showToast('No overflow tasks to move.');
      }
    } catch (err) {
      console.error('Rollover error', err);
      showToast('Failed to move overflow tasks.');
    }
  }

  function openEditTaskModal(task) {
    if (!editTaskModal) return;
    state.editingTaskId = task.id;
    state.editingSubtasks = (task.subtasks || []).map(st => ({ ...st }));

    editTaskTitle.value = task.title || '';
    editTaskMinutes.value = task.estimatedMinutes || 45;
    editTaskStartTime.value = task.scheduledStartTime || '';
    editTaskCategory.value = task.category || 'DEEP_WORK';
    editTaskPriority.value = task.priority || 'MEDIUM';
    editTaskEnergy.value = task.energyDemand || 'MEDIUM';
    if (editSubtaskInput) editSubtaskInput.value = '';

    renderEditSubtasks();
    editTaskModal.classList.add('active');
    setTimeout(() => editTaskTitle.focus(), 50);
  }

  function closeEditTaskModal() {
    if (!editTaskModal) return;
    state.editingTaskId = null;
    state.editingSubtasks = [];
    editTaskModal.classList.remove('active');
  }

  function addSubtaskDraft() {
    if (!editSubtaskInput) return;
    const title = editSubtaskInput.value.trim();
    if (!title) return;
    state.editingSubtasks.push({
      id: `sub-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      title,
      done: false
    });
    editSubtaskInput.value = '';
    renderEditSubtasks();
  }

  function renderEditSubtasks() {
    if (!editSubtasksList) return;
    editSubtasksList.innerHTML = '';
    if (!state.editingSubtasks || state.editingSubtasks.length === 0) {
      editSubtasksList.innerHTML = '<p class="text-xs text-[#666666]">No subtasks yet. Break this task into smaller steps below.</p>';
      return;
    }

    state.editingSubtasks.forEach((st, idx) => {
      const row = document.createElement('div');
      row.className = 'flex items-center justify-between gap-2 rounded-lg border border-[#E5E5E5] bg-[#F8F8F8] px-3 py-1.5 text-xs';
      row.innerHTML = `
        <label class="flex min-w-0 flex-1 cursor-pointer items-center gap-2">
          <input type="checkbox" class="subtask-check h-3.5 w-3.5 accent-[#222222]" ${st.done ? 'checked' : ''}>
          <span class="truncate font-medium ${st.done ? 'line-through text-[#777777]' : 'text-[#222222]'}">${escapeHtml(st.title)}</span>
        </label>
        <button type="button" class="remove-subtask-btn rounded px-1.5 py-0.5 text-[#777777] hover:bg-[#EDEDED] hover:text-[#FA5D29]" aria-label="Remove subtask">✕</button>
      `;
      row.querySelector('.subtask-check').addEventListener('change', (e) => {
        state.editingSubtasks[idx].done = e.target.checked;
        renderEditSubtasks();
      });
      row.querySelector('.remove-subtask-btn').addEventListener('click', () => {
        state.editingSubtasks.splice(idx, 1);
        renderEditSubtasks();
      });
      editSubtasksList.appendChild(row);
    });
  }

  async function handleSaveTaskEdit(e) {
    e.preventDefault();
    if (!state.editingTaskId) return;

    const payload = {
      title: editTaskTitle.value.trim(),
      estimatedMinutes: parseInt(editTaskMinutes.value, 10) || 45,
      category: editTaskCategory.value,
      priority: editTaskPriority.value,
      energyDemand: editTaskEnergy.value,
      scheduledStartTime: editTaskStartTime.value ? editTaskStartTime.value : null,
      subtasks: state.editingSubtasks
    };

    try {
      const res = await apiFetch(`/api/tasks/${state.editingTaskId}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      });
      if (!res.ok) throw new Error('Update failed');
      const updated = await res.json();
      const idx = state.tasks.findIndex(t => t.id === updated.id);
      if (idx !== -1) state.tasks[idx] = updated;
      closeEditTaskModal();
      renderTimeline();
      showToast(`Updated "${updated.title}".`);
    } catch (err) {
      console.error('Failed to update task', err);
      showToast('Failed to update task.');
    }
  }

  function switchDashboardView(viewName) {
    state.activeView = viewName === 'analytics' ? 'analytics' : 'planner';
    const isAnalytics = state.activeView === 'analytics';
    if (plannerView) plannerView.classList.toggle('hidden', isAnalytics);
    if (analyticsView) analyticsView.classList.toggle('hidden', !isAnalytics);
    if (viewPlannerBtn) {
      viewPlannerBtn.classList.toggle('active', !isAnalytics);
      viewPlannerBtn.setAttribute('aria-selected', String(!isAnalytics));
    }
    if (viewAnalyticsBtn) {
      viewAnalyticsBtn.classList.toggle('active', isAnalytics);
      viewAnalyticsBtn.setAttribute('aria-selected', String(isAnalytics));
    }
    if (isAnalytics) {
      loadWeeklyAnalytics();
    }
  }

  async function loadWeeklyAnalytics() {
    try {
      const res = await apiFetch('/api/routine/analytics?days=7');
      const data = await res.json();
      state.analytics = data;
      renderWeeklyAnalytics(data);
    } catch (err) {
      console.error('Failed to load weekly analytics', err);
    }
  }

  function renderWeeklyAnalytics(data) {
    if (!data) return;
    if (analyticsTotalCompleted) analyticsTotalCompleted.textContent = String(data.totalCompleted ?? 0);
    if (analyticsTotalFocus) analyticsTotalFocus.textContent = `${data.totalFocusMinutes ?? 0}m`;
    if (analyticsTotalPomo) analyticsTotalPomo.textContent = String(data.totalPomodoroSessions ?? 0);
    if (analyticsAccuracy && data.habitDrift) {
      const acc = Math.round(data.habitDrift.durationEstimationAccuracy ?? 100);
      analyticsAccuracy.textContent = `${acc}%`;
    }

    if (analyticsWeeklyChart) {
      analyticsWeeklyChart.innerHTML = '';
      const days = data.days || [];
      const maxFocus = Math.max(60, ...days.map(d => d.focusMinutes || 0));
      days.forEach(d => {
        const focus = d.focusMinutes || 0;
        const pct = Math.max(8, Math.round((focus / maxFocus) * 100));
        const dayShort = (d.date || '').slice(5);
        const col = document.createElement('div');
        col.className = 'flex h-full flex-col items-center justify-end gap-1.5';
        col.title = `${d.date}: ${focus}m focus • ${d.tasksCompleted} completed • ${d.pomodoroSessions} pomodoro(s)`;
        col.innerHTML = `
          <span class="text-[11px] font-semibold text-[#222222]">${focus}m</span>
          <div class="w-full rounded-t-md transition-all ${focus > 0 ? 'bg-[#FA5D29]' : 'bg-[#DCDCDC]'}" style="height: ${pct}%"></div>
          <span class="text-[11px] font-medium text-[#555555]">${escapeHtml(dayShort)}</span>
        `;
        analyticsWeeklyChart.appendChild(col);
      });
    }

    if (analyticsCategoriesList) {
      analyticsCategoriesList.innerHTML = '';
      const entries = Object.entries(data.categoryCounts || {});
      if (entries.length === 0) {
        analyticsCategoriesList.innerHTML = '<p class="text-xs text-[#666666]">Add tasks to see category distribution.</p>';
      } else {
        entries.sort((a, b) => b[1] - a[1]).forEach(([cat, count]) => {
          const row = document.createElement('div');
          row.className = 'flex items-center justify-between rounded-lg border border-[#E5E5E5] bg-[#F8F8F8] px-3 py-2 text-xs';
          row.innerHTML = `
            <span class="badge ${getCategoryBadgeClass(cat)}">${escapeHtml(cat)}</span>
            <span class="font-semibold text-[#222222]">${count} task${count === 1 ? '' : 's'}</span>
          `;
          analyticsCategoriesList.appendChild(row);
        });
      }
    }
  }

  function formatDisplayDate(dateStr) {
    if (dateStr === getTodayLocalDate()) return 'Today';
    return dateStr;
  }

  function escapeHtml(str) {
    if (!str) return '';
    return String(str).replace(/[&<>"']/g, m => ({
      '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    })[m]);
  }

  function showToast(msg) {
    document.querySelectorAll('.pulsesched-toast').forEach(el => el.remove());
    const toast = document.createElement('div');
    toast.className = 'pulsesched-toast fixed bottom-6 left-1/2 z-[9999] -translate-x-1/2 rounded-lg border border-black/15 bg-[#222222] px-5 py-3 text-sm font-medium text-white shadow-xl';
    toast.textContent = msg;
    document.body.appendChild(toast);
    setTimeout(() => {
      toast.remove();
    }, 3500);
  }
});
