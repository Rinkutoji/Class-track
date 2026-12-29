export function errorMessage(error) {
  const fromApi = error.response?.data?.error?.message;
  if (fromApi) return fromApi;
  if (!error.response) return 'Cannot reach the server. Check your connection and try again.';
  return 'The server is not available. Try again in a moment.';
}

/** Turns the API's validation details into { fieldName: message }. */
export function fieldErrors(error) {
  const details = error.response?.data?.error?.details ?? [];
  return Object.fromEntries(details.map(({ field, message }) => [field, message]));
}
