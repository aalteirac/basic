const form = document.getElementById('picture-form');
const animalInput = document.getElementById('animal');
const countInput = document.getElementById('count');
const statusLine = document.getElementById('status');
const picture = document.getElementById('picture');
const buttons = form.querySelectorAll('button');

form.addEventListener('submit', event => {
    event.preventDefault();
    run(fetchAndShow);
});

document.getElementById('show-latest').addEventListener('click', () => run(async () => {
    const animal = animalInput.value;
    await showLatest(animal);
    showStatus(`Latest ${animal} picture.`);
}));

async function fetchAndShow() {
    const animal = animalInput.value;
    const response = await callApi('/api/pictures', {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({animal, count: Number(countInput.value)})
    });
    const saved = await response.json();
    await showLatest(animal);
    showStatus(`Saved ${saved.length} ${animal} picture(s). Showing the newest.`);
}

async function showLatest(animal) {
    const response = await callApi(`/api/pictures/${animal}/latest`);
    const blob = await response.blob();
    URL.revokeObjectURL(picture.src);
    picture.src = URL.createObjectURL(blob);
    picture.alt = `A ${animal}`;
    picture.hidden = false;
}

// Returns the response, or throws an Error with a message that is safe to show to the user.
async function callApi(url, options) {
    let response;
    try {
        response = await fetch(url, options);
    } catch (error) {
        console.error('Network error calling', url, error);
        throw new Error('Cannot reach the server. Is it running?');
    }
    if (!response.ok) {
        const problem = await response.json().catch(() => ({}));
        const requestId = problem.requestId || response.headers.get('X-Request-Id');
        console.error('API error', {url, status: response.status, requestId, detail: problem.detail});
        throw new Error(`${problem.detail || 'Request failed'} (HTTP ${response.status}, request id ${requestId})`);
    }
    return response;
}

// Runs one action at a time and reports its failure on the page.
async function run(action) {
    buttons.forEach(button => button.disabled = true);
    showStatus('Working...');
    try {
        await action();
    } catch (error) {
        picture.hidden = true;
        showStatus(error.message, true);
    } finally {
        buttons.forEach(button => button.disabled = false);
    }
}

function showStatus(message, isError = false) {
    statusLine.textContent = message;
    statusLine.classList.toggle('error', isError);
}
