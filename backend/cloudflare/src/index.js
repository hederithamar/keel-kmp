import { createGate } from "./gate.js";

// One per process: that way it remembers Google's keys and what Firestore says between requests.
let gate;

export default {
  fetch(request, env) {
    gate ??= createGate(env);
    return gate(request);
  },
};
