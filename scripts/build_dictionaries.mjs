#!/usr/bin/env node
/**
 * Builds built-in Simplified Chinese (builtin_zh_cn.json) and Traditional Chinese
 * (builtin_zh_tw.json) dictionaries for Antigravity Chinese change by merging:
 *   1. antigravity-cn-community/Antigravity-Chinese-Localization (MIT)
 *   2. qqxpee/antigravity2-cn (MIT)
 *   3. Curated Antigravity Android mobile high-frequency UI entries
 *
 * Usage:
 *   node scripts/build_dictionaries.mjs           # direct HTTPS fetch
 *   node scripts/build_dictionaries.mjs --use-gh  # fetch via GitHub CLI (gh api)
 */

import fs from "node:fs";
import path from "node:path";
import vm from "node:vm";
import { execFileSync } from "node:child_process";
import { fileURLToPath } from "node:url";

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const ROOT = path.resolve(__dirname, "..");
const OUT_DIR = path.join(ROOT, "app", "src", "main", "assets", "packs");

const USE_GH = process.argv.includes("--use-gh");
const FROM_DIR_IDX = process.argv.indexOf("--from-dir");
const FROM_DIR = FROM_DIR_IDX >= 0 ? process.argv[FROM_DIR_IDX + 1] : null;
const DEFAULT_GH_WIN =
  "C:\\Users\\10482\\.gemini\\config\\plugins\\github\\skills\\github\\scripts\\gh.cmd";
const GH_BIN =
  process.env.GH_BIN ||
  (process.platform === "win32" && fs.existsSync(DEFAULT_GH_WIN)
    ? DEFAULT_GH_WIN
    : "gh");

const REPO1 = "antigravity-cn-community/Antigravity-Chinese-Localization";
const REPO2 = "qqxpee/antigravity2-cn";
const DICT_FILES = [
  "common.json",
  "menu_nav.json",
  "page_agents.json",
  "page_main.json",
  "page_mcp_knowledge.json",
  "page_settings.json",
];

// Curated mobile-first high-frequency UI entries (Simplified Chinese)
const MOBILE_ZH_CN = {
  "Antigravity": "Antigravity",
  "New conversation": "新建对话",
  "New Conversation": "新建对话",
  "New chat": "新建聊天",
  "New Chat": "新建聊天",
  "Conversations": "对话列表",
  "Recent conversations": "最近对话",
  "Search conversations": "搜索对话",
  "Workspaces": "工作区",
  "Open workspace": "打开工作区",
  "Switch workspace": "切换工作区",
  "Select workspace": "选择工作区",
  "Models": "模型",
  "Select model": "选择模型",
  "Model": "模型",
  "Plan mode": "规划模式",
  "Plan Mode": "规划模式",
  "Fast mode": "快速模式",
  "Review": "审查",
  "Review changes": "审查变更",
  "Diff": "差异",
  "View diff": "查看差异",
  "Files changed": "已变更文件",
  "Changed files": "变更文件",
  "Terminal": "终端",
  "Output": "输出",
  "Logs": "日志",
  "Tasks": "任务",
  "Background tasks": "后台任务",
  "Artifacts": "产物",
  "Subagents": "子智能体",
  "Agents": "智能体",
  "Waiting for approval": "等待审批",
  "Waiting for your approval": "等待你的审批",
  "Needs approval": "需要审批",
  "Approval required": "需要批准",
  "Confirm command": "确认命令",
  "Run command": "运行命令",
  "Allow once": "仅允许本次",
  "Always allow": "始终允许",
  "Allow": "允许",
  "Deny": "拒绝",
  "Approve": "批准",
  "Approve all": "全部批准",
  "Reject": "驳回",
  "Reject all": "全部驳回",
  "Accept": "接受",
  "Accept all": "全部接受",
  "Skip": "跳过",
  "Continue": "继续",
  "Proceed": "继续执行",
  "Pause": "暂停",
  "Resume": "恢复",
  "Stop": "停止",
  "Stop generating": "停止生成",
  "Cancel": "取消",
  "Retry": "重试",
  "Try again": "重试",
  "Regenerate": "重新生成",
  "Running": "运行中",
  "Running...": "运行中…",
  "Thinking": "思考中",
  "Thinking...": "思考中…",
  "Generating": "生成中",
  "Generating...": "生成中…",
  "Analyzing": "分析中",
  "Analyzing...": "分析中…",
  "Executing": "执行中",
  "Executing...": "执行中…",
  "Working...": "处理中…",
  "Completed": "已完成",
  "Task complete": "任务完成",
  "Done": "完成",
  "Finished": "已结束",
  "Stopped": "已停止",
  "Failed": "失败",
  "Error": "错误",
  "Idle": "空闲",
  "Ready": "就绪",
  "Send": "发送",
  "Send message": "发送消息",
  "Ask anything...": "输入指令或提问…",
  "Type a message...": "输入消息…",
  "Attach file": "添加附件",
  "Add image": "添加图片",
  "Copy": "复制",
  "Copied": "已复制",
  "Share": "分享",
  "Pin": "置顶",
  "Archive": "归档",
  "Delete": "删除",
  "Rename": "重命名",
  "Edit": "编辑",
  "Save": "保存",
  "Close": "关闭",
  "Back": "返回",
  "Done editing": "完成编辑",
  "Settings": "设置",
  "Preferences": "偏好设置",
  "Account": "账号",
  "Sign in": "登录",
  "Sign out": "退出登录",
  "Notifications": "通知",
  "Appearance": "外观",
  "Theme": "主题",
  "Dark": "深色",
  "Light": "浅色",
  "System": "跟随系统",
  "Language": "语言",
  "Permissions": "权限",
  "Auto-approve": "自动审批",
  "Ask before running": "运行前询问",
  "Expand": "展开",
  "Collapse": "折叠",
  "Show more": "显示更多",
  "Show less": "收起",
  "Refresh": "刷新",
  "Synced": "已同步",
  "Connecting...": "连接中…",
  "Offline": "离线",
  "Online": "在线",
  "No conversations yet": "暂无对话",
  "Start a new conversation": "开始新对话",
  "Quota": "配额",
  "Usage": "用量",
  "History": "历史记录",
  "Plugins": "插件",
  "Skills": "技能",
  "MCP Servers": "MCP 服务",
  "Browser": "浏览器",
  "Preview": "预览",
};

// Curated mobile-first high-frequency UI entries (Traditional Chinese)
const MOBILE_ZH_TW = {
  "Antigravity": "Antigravity",
  "New conversation": "新增對話",
  "New Conversation": "新增對話",
  "New chat": "新增聊天",
  "New Chat": "新增聊天",
  "Conversations": "對話清單",
  "Recent conversations": "最近對話",
  "Search conversations": "搜尋對話",
  "Workspaces": "工作區",
  "Open workspace": "開啟工作區",
  "Switch workspace": "切換工作區",
  "Select workspace": "選擇工作區",
  "Models": "模型",
  "Select model": "選擇模型",
  "Model": "模型",
  "Plan mode": "規劃模式",
  "Plan Mode": "規劃模式",
  "Fast mode": "快速模式",
  "Review": "審查",
  "Review changes": "審查變更",
  "Diff": "差異",
  "View diff": "檢視差異",
  "Files changed": "已變更檔案",
  "Changed files": "變更檔案",
  "Terminal": "終端機",
  "Output": "輸出",
  "Logs": "日誌",
  "Tasks": "任務",
  "Background tasks": "背景任務",
  "Artifacts": "產物",
  "Subagents": "子智慧體",
  "Agents": "智慧體",
  "Waiting for approval": "等待核准",
  "Waiting for your approval": "等待你的核准",
  "Needs approval": "需要核准",
  "Approval required": "需要核准",
  "Confirm command": "確認指令",
  "Run command": "執行指令",
  "Allow once": "僅允許本次",
  "Always allow": "一律允許",
  "Allow": "允許",
  "Deny": "拒絕",
  "Approve": "核准",
  "Approve all": "全部核准",
  "Reject": "駁回",
  "Reject all": "全部駁回",
  "Accept": "接受",
  "Accept all": "全部接受",
  "Skip": "略過",
  "Continue": "繼續",
  "Proceed": "繼續執行",
  "Pause": "暫停",
  "Resume": "繼續",
  "Stop": "停止",
  "Stop generating": "停止生成",
  "Cancel": "取消",
  "Retry": "重試",
  "Try again": "重試",
  "Regenerate": "重新生成",
  "Running": "執行中",
  "Running...": "執行中…",
  "Thinking": "思考中",
  "Thinking...": "思考中…",
  "Generating": "生成中",
  "Generating...": "生成中…",
  "Analyzing": "分析中",
  "Analyzing...": "分析中…",
  "Executing": "執行中",
  "Executing...": "執行中…",
  "Working...": "處理中…",
  "Completed": "已完成",
  "Task complete": "任務完成",
  "Done": "完成",
  "Finished": "已結束",
  "Stopped": "已停止",
  "Failed": "失敗",
  "Error": "錯誤",
  "Idle": "閒置",
  "Ready": "就緒",
  "Send": "傳送",
  "Send message": "傳送訊息",
  "Ask anything...": "輸入指令或提問…",
  "Type a message...": "輸入訊息…",
  "Attach file": "加入附件",
  "Add image": "加入圖片",
  "Copy": "複製",
  "Copied": "已複製",
  "Share": "分享",
  "Pin": "置頂",
  "Archive": "封存",
  "Delete": "刪除",
  "Rename": "重新命名",
  "Edit": "編輯",
  "Save": "儲存",
  "Close": "關閉",
  "Back": "返回",
  "Done editing": "完成編輯",
  "Settings": "設定",
  "Preferences": "偏好設定",
  "Account": "帳號",
  "Sign in": "登入",
  "Sign out": "登出",
  "Notifications": "通知",
  "Appearance": "外觀",
  "Theme": "主題",
  "Dark": "深色",
  "Light": "淺色",
  "System": "跟隨系統",
  "Language": "語言",
  "Permissions": "權限",
  "Auto-approve": "自動核准",
  "Ask before running": "執行前詢問",
  "Expand": "展開",
  "Collapse": "收合",
  "Show more": "顯示更多",
  "Show less": "收合",
  "Refresh": "重新整理",
  "Synced": "已同步",
  "Connecting...": "連線中…",
  "Offline": "離線",
  "Online": "線上",
  "No conversations yet": "尚無對話",
  "Start a new conversation": "開始新對話",
  "Quota": "配額",
  "Usage": "用量",
  "History": "歷史紀錄",
  "Plugins": "外掛",
  "Skills": "技能",
  "MCP Servers": "MCP 服務",
  "Browser": "瀏覽器",
  "Preview": "預覽",
};

const CJK_RE = /[\u4e00-\u9fff\u3040-\u30ff\uac00-\ud7af]/;
const ONLY_PUNCT_NUM_RE = /^[\d\s\p{P}\p{S}]+$/u;

function fetchViaGh(repo, filePath) {
  const endpoint = `repos/${repo}/contents/${filePath}`;
  const isCmd = process.platform === "win32" && /\.cmd$/i.test(GH_BIN);
  const args = [
    "api",
    "-H",
    "Accept: application/vnd.github.raw",
    endpoint,
  ];
  const opts = {
    encoding: "utf8",
    maxBuffer: 25 * 1024 * 1024,
  };
  if (isCmd) {
    return execFileSync("cmd.exe", ["/d", "/s", "/c", GH_BIN, ...args], opts);
  }
  return execFileSync(GH_BIN, args, opts);
}

async function fetchFile(repo, filePath) {
  if (FROM_DIR) {
    const localPath = path.join(FROM_DIR, repo.replace("/", "__"), filePath);
    if (!fs.existsSync(localPath)) {
      throw new Error(`Missing local upstream file: ${localPath}`);
    }
    return fs.readFileSync(localPath, "utf8");
  }
  if (USE_GH) {
    return fetchViaGh(repo, filePath);
  }
  const url = `https://raw.githubusercontent.com/${repo}/HEAD/${filePath}`;
  try {
    const res = await fetch(url);
    if (!res.ok) throw new Error(`HTTP ${res.status} for ${url}`);
    return await res.text();
  } catch (err) {
    console.warn(`Direct fetch failed (${err.message}), trying gh api...`);
    return fetchViaGh(repo, filePath);
  }
}

function isValidKey(k) {
  if (typeof k !== "string") return false;
  const trimmed = k.trim();
  if (trimmed.length < 1 || trimmed.length > 160) return false;
  if (CJK_RE.test(trimmed)) return false;
  if (ONLY_PUNCT_NUM_RE.test(trimmed)) return false;
  if (/^https?:\/\//i.test(trimmed)) return false;
  if (/[\r\n]/.test(trimmed)) return false;
  return true;
}

function mergeClean(target, source) {
  if (!source || typeof source !== "object") return 0;
  let added = 0;
  for (const [rawKey, rawVal] of Object.entries(source)) {
    if (typeof rawKey !== "string" || typeof rawVal !== "string") continue;
    const key = rawKey.trim();
    const val = rawVal.trim();
    if (!val || !isValidKey(key)) continue;
    if (target[key] === undefined) {
      target[key] = val;
      added++;
    }
  }
  return added;
}

function parseDictionaryJs(code) {
  const sandbox = {
    module: { exports: {} },
    exports: {},
  };
  vm.runInNewContext(code, sandbox, { timeout: 5000 });
  const exported = sandbox.module.exports || {};
  return {
    dictionary: exported.dictionary || {},
    coreWords: exported.coreWords || {},
  };
}

function writeSortedJson(filePath, obj) {
  const sorted = {};
  for (const key of Object.keys(obj).sort((a, b) => a.localeCompare(b, "en"))) {
    sorted[key] = obj[key];
  }
  fs.mkdirSync(path.dirname(filePath), { recursive: true });
  fs.writeFileSync(filePath, JSON.stringify(sorted, null, 2) + "\n", "utf8");
  return { count: Object.keys(sorted).length, bytes: fs.statSync(filePath).size };
}

async function main() {
  const zhCn = {};
  const zhTw = {};

  // 1. Mobile curated overlay gets highest priority
  mergeClean(zhCn, MOBILE_ZH_CN);
  mergeClean(zhTw, MOBILE_ZH_TW);

  // 2. Fetch upstream Repo 2 (qqxpee/antigravity2-cn) dicts & dicts_tw
  console.log(`Fetching dictionaries from ${REPO2}...`);
  for (const file of DICT_FILES) {
    try {
      const cnJson = JSON.parse(await fetchFile(REPO2, `dicts/${file}`));
      const n = mergeClean(zhCn, cnJson);
      console.log(`  dicts/${file}: +${n}`);
    } catch (err) {
      console.warn(`  WARN dicts/${file}: ${err.message}`);
    }
    try {
      const twJson = JSON.parse(await fetchFile(REPO2, `dicts_tw/${file}`));
      const n = mergeClean(zhTw, twJson);
      console.log(`  dicts_tw/${file}: +${n}`);
    } catch (err) {
      console.warn(`  WARN dicts_tw/${file}: ${err.message}`);
    }
  }

  // 3. Fetch upstream Repo 1 (antigravity-cn-community/Antigravity-Chinese-Localization) src/dictionary.js
  console.log(`Fetching src/dictionary.js from ${REPO1}...`);
  const dictJs = await fetchFile(REPO1, "src/dictionary.js");
  const { dictionary, coreWords } = parseDictionaryJs(dictJs);
  const addedMain = mergeClean(zhCn, dictionary);
  const addedCore = mergeClean(zhCn, coreWords);
  console.log(`  src/dictionary.js: +${addedMain} dictionary, +${addedCore} coreWords`);

  // 4. Write output packs
  const cnStats = writeSortedJson(path.join(OUT_DIR, "builtin_zh_cn.json"), zhCn);
  const twStats = writeSortedJson(path.join(OUT_DIR, "builtin_zh_tw.json"), zhTw);

  console.log(
    `\nGenerated builtin_zh_cn.json: ${cnStats.count} entries (${cnStats.bytes} bytes)`
  );
  console.log(
    `Generated builtin_zh_tw.json: ${twStats.count} entries (${twStats.bytes} bytes)`
  );

  if (cnStats.count < 1000 || twStats.count < 1000) {
    throw new Error(
      `Dictionary entry count unexpectedly low (zh-CN=${cnStats.count}, zh-TW=${twStats.count})`
    );
  }
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
