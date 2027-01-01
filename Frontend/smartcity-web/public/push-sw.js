/* Urban Incident — Web Push service worker.
   Shows the notification even when the app is closed; tapping it opens the related incident. */
self.addEventListener('push', function (event) {
  let data = { title: 'Urban Incident', body: 'You have an update on an incident.' };
  try { data = Object.assign(data, event.data ? event.data.json() : {}); } catch (e) { /* keep defaults */ }
  event.waitUntil(
    self.registration.showNotification(data.title, {
      body: data.body,
      icon: '/favicon.ico',
      badge: '/favicon.ico',
      tag: data.incidentId ? 'incident-' + data.incidentId : undefined,
      data: { url: data.url || '/urban-incident', incidentId: data.incidentId || null }
    })
  );
});

self.addEventListener('notificationclick', function (event) {
  event.notification.close();
  const url = (event.notification.data && event.notification.data.url) || '/urban-incident';
  event.waitUntil(
    self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then(function (clients) {
      for (const client of clients) {
        if ('focus' in client) {
          client.navigate(url);
          return client.focus();
        }
      }
      return self.clients.openWindow(url);
    })
  );
});
