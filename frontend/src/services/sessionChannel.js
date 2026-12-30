/**
 * Tells the other tabs of this browser that someone signed in or out. One channel object
 * both sends and listens, because a channel does not receive its own messages.
 */
const channel = new BroadcastChannel('classtrack-session');

export function announceSession(event) {
  channel.postMessage(event);
}

/** Returns a function that stops listening. */
export function onSessionAnnounced(handler) {
  channel.onmessage = ({ data }) => handler(data);
  return () => {
    channel.onmessage = null;
  };
}
