document.addEventListener('DOMContentLoaded', () => {
    
    // Load saved notes
    chrome.storage.local.get(['researchNotes'], function(result) {
        if (result.researchNotes) {
            document.getElementById('notes').value = result.researchNotes;
        }
    });

    document.getElementById('summarizeBtn').addEventListener('click', () => performAction('summarize'));
    document.getElementById('suggestBtn').addEventListener('click', () => performAction('suggest'));
    document.getElementById('saveNotesBtn').addEventListener('click', saveNotes);
    document.getElementById('historyBtn').addEventListener('click', fetchHistory);
});

// Helper to toggle spinner
function toggleLoader(show) {
    const spinner = document.getElementById('loadingSpinner');
    spinner.style.display = show ? 'flex' : 'none';
}

async function performAction(operationType) {
    try {
        const [tab] = await chrome.tabs.query({ active: true, currentWindow: true });
        const [{ result }] = await chrome.scripting.executeScript({
            target: { tabId: tab.id },
            function: () => window.getSelection().toString()
        });

        if (!result) {
            showResult('⚠️ Please select some text on the page first.');
            return;
        }

        // 1. Show Spinner & Clear previous result
        document.getElementById('results').innerHTML = '';
        toggleLoader(true);

        const response = await fetch('http://localhost:8080/api/research/process', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ content: result, operation: operationType })
        });

        if (!response.ok) throw new Error(`API Error: ${response.status}`);

        const text = await response.text();
        
        // 2. Hide Spinner & Show Result
        toggleLoader(false);
        showResult(text.replace(/\n/g, '<br>'), operationType);

    } catch (error) {
        toggleLoader(false);
        showResult('❌ Error: ' + error.message);
    }
}

async function saveNotes() {
    const notes = document.getElementById('notes').value;
    const btn = document.getElementById('saveNotesBtn');
    
    btn.innerText = '⏳ Saving...';
    
    chrome.storage.local.set({ 'researchNotes': notes }, function() {
        btn.innerText = '✅ Saved!';
        btn.style.backgroundColor = '#219150';
        setTimeout(() => {
            btn.innerText = '💾 Save Notes';
            btn.style.backgroundColor = '#27ae60';
        }, 1500);
    });
}

async function fetchHistory() {
    const resultsDiv = document.getElementById('results');
    resultsDiv.innerHTML = ''; // Clear previous
    toggleLoader(true); // Show spinner

    try {
        const response = await fetch('http://localhost:8080/api/research/history');
        if (!response.ok) throw new Error('Failed to fetch history');

        const historyList = await response.json();
        toggleLoader(false); // Hide spinner

        if (historyList.length === 0) {
            resultsDiv.innerHTML = '<div class="result-item">No history found.</div>';
            return;
        }

        historyList.forEach(item => {
            // Determine color based on operation
            const labelColor = item.operation === 'summarize' ? '#1a73e8' : '#8e44ad';
            
            const historyItem = `
                <div class="result-item" style="border-left-color: ${labelColor}">
                    <div class="result-meta" style="color: ${labelColor}">
                        ${item.operation.toUpperCase()} • ${new Date(item.timestamp).toLocaleString()}
                    </div>
                    <div class="result-content">
                        ${item.aiResponse.replace(/\n/g, '<br>')}
                    </div>
                </div>
            `;
            resultsDiv.innerHTML += historyItem;
        });

    } catch (error) {
        toggleLoader(false);
        resultsDiv.innerHTML = `<div class="result-item" style="color:red">Error: ${error.message}</div>`;
    }
}

function showResult(content, type = 'RESULT') {
    const color = type === 'summarize' ? '#1a73e8' : (type === 'suggest' ? '#8e44ad' : '#333');
    document.getElementById('results').innerHTML = `
        <div class="result-item" style="border-left-color: ${color}">
            <div class="result-meta" style="color: ${color}">${type.toUpperCase()}</div>
            <div class="result-content">${content}</div>
        </div>`;
}