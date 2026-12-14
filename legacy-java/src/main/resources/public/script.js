const form = document.querySelector("#task-form");
const taskIdInput = document.querySelector("#task-id");
const descriptionInput = document.querySelector("#description");
const priceInput = document.querySelector("#price");
const additionalInput = document.querySelector("#additional");
const submitButton = document.querySelector("#submit-button");
const cancelEdit = document.querySelector("#cancel-edit");
const message = document.querySelector("#message");
const tasksBody = document.querySelector("#tasks");

async function api(url, options, showMessage = true) {
  const response = await fetch(url, options);
  const body = await response.json();
  if (showMessage) {
    message.textContent = body.message || "";
    message.className = body.ok ? "success" : "refusal";
  }
  if (!response.ok) throw body;
  return body;
}

function escapeHtml(value) {
  return String(value)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;");
}

async function loadTasks(preserveMessage = false) {
  try {
    const body = await api("/api/autoservice", undefined, !preserveMessage);
    tasksBody.innerHTML = body.tasks.map(task => `
      <tr>
        <td>${escapeHtml(task.taskId)}</td>
        <td>${escapeHtml(task.description)}</td>
        <td>${escapeHtml(task.price)} UAH</td>
        <td>${task.additional ? "Так" : "Ні"}</td>
        <td>${escapeHtml(task.approvalStatus)}</td>
        <td>${task.completed ? "Так" : "Ні"}</td>
        <td>
          <button type="button" class="edit" data-id="${escapeHtml(task.taskId)}">Змінити</button>
          <button type="button" class="delete" data-id="${escapeHtml(task.taskId)}">Видалити</button>
        </td>
      </tr>`).join("");
  } catch (error) {
    tasksBody.innerHTML = "";
  }
}

form.addEventListener("submit", async event => {
  event.preventDefault();
  const taskId = taskIdInput.value;
  const body = {
    description: descriptionInput.value,
    price: priceInput.value
  };
  if (!taskId) body.additional = additionalInput.checked;
  try {
    await api(taskId ? `/api/autoservice/${encodeURIComponent(taskId)}` : "/api/autoservice", {
      method: taskId ? "PUT" : "POST",
      headers: {"Content-Type": "application/json"},
      body: JSON.stringify(body)
    });
    resetForm();
    await loadTasks(true);
  } catch (_) {}
});

tasksBody.addEventListener("click", async event => {
  const edit = event.target.closest(".edit");
  if (edit) {
    const row = edit.closest("tr");
    taskIdInput.value = edit.dataset.id;
    descriptionInput.value = row.children[1].textContent;
    priceInput.value = row.children[2].textContent.replace(" UAH", "");
    additionalInput.checked = row.children[3].textContent === "Так";
    additionalInput.disabled = true;
    submitButton.textContent = "Зберегти";
    cancelEdit.hidden = false;
  }
  const remove = event.target.closest(".delete");
  if (remove && confirm("Видалити ремонтну роботу?")) {
    try {
      await api(`/api/autoservice/${encodeURIComponent(remove.dataset.id)}`, {method: "DELETE"});
      await loadTasks(true);
    } catch (_) {}
  }
});

cancelEdit.addEventListener("click", resetForm);

function resetForm() {
  form.reset();
  taskIdInput.value = "";
  additionalInput.disabled = false;
  submitButton.textContent = "Додати";
  cancelEdit.hidden = true;
}

loadTasks();
