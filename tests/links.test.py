"""Check local HTML href/src targets; external and dynamic URLs need separate checks."""
from html.parser import HTMLParser
from pathlib import Path
from urllib.parse import unquote, urlsplit

errors = []
checked = 0
class Inspector(HTMLParser):
    def __init__(self, path):
        super().__init__()
        self.path = path
    def handle_starttag(self, tag, attributes):
        global checked
        attrs = dict(attributes)
        for key in ('href', 'src'):
            value = attrs.get(key, '')
            if not value or value.startswith(('#', 'mailto:', 'data:', 'javascript:')):
                continue
            parsed = urlsplit(value)
            if parsed.scheme or parsed.netloc:
                continue
            checked += 1
            if not (self.path.parent / unquote(parsed.path)).exists():
                errors.append(f'{self.path}: {value}')

for path in Path('.').rglob('*.html'):
    inspector = Inspector(path)
    inspector.feed(path.read_text(encoding='utf-8'))
if errors:
    raise SystemExit('\n'.join(errors))
print(f'{checked} static local links and resources exist.')
