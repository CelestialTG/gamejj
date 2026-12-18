/* Client-side validation only; move validation and secrets to the user's backend. */
window.archiveKeys = (() => {
  'use strict';
  const fragments = ['NORTHWINDOWSHOLDTHESTORM', 'THELASTSIGNALREACHESHOME'];
  const normalize = value => String(value).trim().toUpperCase().replace(/\s+/g, '');
  return {
    fragments,
    validate(values) {
      return Array.isArray(values) && values.length === 3 &&
        values.every((value, i) => normalize(value) === [fragments[0], fragments[1], 'BBD'][i]);
    }
  };
})();
