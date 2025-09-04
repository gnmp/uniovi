document.addEventListener('DOMContentLoaded', () => {
    const startButton = document.getElementById('startButton');
    const stopButton = document.getElementById('stopButton');
    const intervalInput = document.getElementById('interval');

    let reminderIntervalId = null;

    // Function to show notification
    function showNotification() {
        new Notification('Time to drink water!', {
            body: 'Stay hydrated! Take a moment to drink a glass of water.'
        });
    }

    // Event listener for startButton
    startButton.addEventListener('click', () => {
        // First, check if notifications are supported
        if (!("Notification" in window)) {
            alert("This browser does not support desktop notification");
            return;
        }

        // Request permission
        Notification.requestPermission().then(permission => {
            if (permission === 'granted') {
                const intervalMinutes = parseInt(intervalInput.value, 10);
                if (isNaN(intervalMinutes) || intervalMinutes <= 0) {
                    alert('Please enter a valid interval in minutes.');
                    return;
                }

                const intervalMilliseconds = intervalMinutes * 60 * 1000;

                // Start the reminder
                reminderIntervalId = setInterval(showNotification, intervalMilliseconds);

                // Update UI
                startButton.disabled = true;
                stopButton.disabled = false;
                intervalInput.disabled = true;

                // Show an immediate notification to confirm it's working
                new Notification('Reminders Started!', {
                    body: `You will be reminded to drink water every ${intervalMinutes} minutes.`
                });

            } else {
                alert('Notification permission denied. Please enable notifications to use this feature.');
            }
        });
    });

    // Event listener for stopButton
    stopButton.addEventListener('click', () => {
        if (reminderIntervalId) {
            clearInterval(reminderIntervalId);
            reminderIntervalId = null;

            // Update UI
            startButton.disabled = false;
            stopButton.disabled = true;
            intervalInput.disabled = false;
        }
    });
});
