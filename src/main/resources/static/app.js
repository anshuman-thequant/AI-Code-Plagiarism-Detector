const fileInput = document.getElementById("sourceFiles");
const fileList = document.getElementById("fileList");
const analyzeButton = document.getElementById("analyzeButton");
const thresholdInput = document.getElementById("threshold");
const thresholdValue = document.getElementById("thresholdValue");
const dropzone = document.getElementById("dropzone");
const clearFilesButton = document.getElementById("clearFiles");
const downloadCsvButton = document.getElementById("downloadCsv");

let selectedFiles = [];
let latestReport = null;

const allowedExtensions = new Set(["java", "c", "h", "cpp", "cc", "hpp", "js", "py"]);

function extensionOf(name) {
  return name.includes(".") ? name.split(".").pop().toLowerCase() : "";
}

function updateFileList() {
  fileList.replaceChildren();
  if (selectedFiles.length === 0) {
    const empty = document.createElement("li");
    empty.className = "empty-files";
    empty.textContent = "No files selected yet.";
    fileList.append(empty);
  } else {
    selectedFiles.forEach((file) => {
      const item = document.createElement("li");
      item.textContent = `${file.name} · ${(file.size / 1024).toFixed(1)} KB`;
      fileList.append(item);
    });
  }
  analyzeButton.disabled = selectedFiles.length < 2;
}

function addFiles(fileCollection) {
  const incoming = Array.from(fileCollection);
  const invalid = incoming.filter((file) =>
    !allowedExtensions.has(extensionOf(file.name)) || file.size > 2 * 1024 * 1024
  );
  if (invalid.length) {
    showError(`Unsupported or oversized file(s): ${invalid.map((file) => file.name).join(", ")}. Use supported source files up to 2 MB each.`);
  }
  const valid = incoming.filter((file) =>
    allowedExtensions.has(extensionOf(file.name)) && file.size <= 2 * 1024 * 1024
  );
  const known = new Set(selectedFiles.map((file) => `${file.name}:${file.size}:${file.lastModified}`));
  selectedFiles = [...selectedFiles, ...valid.filter((file) =>
    !known.has(`${file.name}:${file.size}:${file.lastModified}`)
  )].slice(0, 20);
  if (incoming.length + selectedFiles.length > 20) {
    showError("A maximum of 20 files can be compared at once.");
  }
  updateFileList();
}

fileInput.addEventListener("change", (event) => {
  addFiles(event.target.files);
  fileInput.value = "";
});

clearFilesButton.addEventListener("click", () => {
  selectedFiles = [];
  latestReport = null;
  updateFileList();
  showState("welcome");
  downloadCsvButton.disabled = true;
});

thresholdInput.addEventListener("input", () => {
  thresholdValue.value = `${thresholdInput.value}%`;
});

["dragenter", "dragover"].forEach((eventName) => {
  dropzone.addEventListener(eventName, (event) => {
    event.preventDefault();
    dropzone.classList.add("dragover");
  });
});
["dragleave", "drop"].forEach((eventName) => {
  dropzone.addEventListener(eventName, (event) => {
    event.preventDefault();
    dropzone.classList.remove("dragover");
  });
});
dropzone.addEventListener("drop", (event) => addFiles(event.dataTransfer.files));

function showState(state) {
  document.getElementById("welcomeState").classList.toggle("hidden", state !== "welcome");
  document.getElementById("loadingState").classList.toggle("hidden", state !== "loading");
  document.getElementById("reportState").classList.toggle("hidden", state !== "report");
  document.getElementById("errorState").classList.add("hidden");
}
function showError(message) {
  const error = document.getElementById("errorState");
  error.textContent = message;
  error.classList.remove("hidden");
}

analyzeButton.addEventListener("click", async () => {
  if (selectedFiles.length < 2) return;
  const body = new FormData();
  selectedFiles.forEach((file) => body.append("files", file, file.name));
  body.append("threshold", thresholdInput.value);

  analyzeButton.disabled = true;
  showState("loading");
  try {
    const response = await fetch("/api/analyze", { method: "POST", body });
    const data = await response.json();
    if (!response.ok) throw new Error(data.error || "Analysis failed.");
    latestReport = data;
    renderReport(data);
    showState("report");
    downloadCsvButton.disabled = false;
  } catch (error) {
    showState("welcome");
    showError(error.message || "Could not connect to the analysis server.");
    downloadCsvButton.disabled = true;
  } finally {
    analyzeButton.disabled = selectedFiles.length < 2;
  }
});

function renderReport(report) {
  const comparisons = report.comparisons || [];
  document.getElementById("summaryFiles").textContent = report.files.length;
  document.getElementById("summaryPairs").textContent = comparisons.length;
  document.getElementById("summaryFlagged").textContent =
    comparisons.filter((pair) => pair.reviewRecommended).length;

  const body = document.getElementById("resultsBody");
  body.replaceChildren();
  comparisons.forEach((pair) => {
    const row = document.createElement("tr");
    const values = [
      `${pair.fileA} ↔ ${pair.fileB}`,
      `${pair.cosineScore.toFixed(2)}%`,
      `${pair.ngramScore.toFixed(2)}%`,
      `${pair.winnowingScore.toFixed(2)}%`,
      `${pair.combinedScore.toFixed(2)}%`
    ];
    values.forEach((value, index) => {
      const cell = document.createElement("td");
      cell.textContent = value;
      if (index === 4) cell.className = `score${pair.reviewRecommended ? " high" : ""}`;
      row.append(cell);
    });
    const statusCell = document.createElement("td");
    const badge = document.createElement("span");
    badge.className = `status${pair.reviewRecommended ? "" : " clear"}`;
    badge.textContent = pair.reviewRecommended ? "Review" : "Below threshold";
    statusCell.append(badge);
    row.append(statusCell);
    body.append(row);
  });
}

downloadCsvButton.addEventListener("click", () => {
  if (!latestReport) return;
  const columns = ["File A", "File B", "Cosine (%)", "5-gram Jaccard (%)", "Winnowing (%)", "Combined (%)", "Review recommended"];
  const rows = latestReport.comparisons.map((pair) => [
    pair.fileA, pair.fileB, pair.cosineScore, pair.ngramScore,
    pair.winnowingScore, pair.combinedScore, pair.reviewRecommended
  ]);
  const escape = (value) => `"${String(value).replaceAll('"', '""')}"`;
  const csv = [columns, ...rows].map((row) => row.map(escape).join(",")).join("\r\n");
  const blob = new Blob([csv], { type: "text/csv;charset=utf-8" });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = "code-similarity-report.csv";
  link.click();
  URL.revokeObjectURL(url);
});

updateFileList();
