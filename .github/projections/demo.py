"""Read the demo's Session slice. Projections supplies the revision and Python SDK."""
import re
import sys
from pathlib import Path

from projections import request, result

lens = sys.argv[1]
nodes = {}
edges = {}
root = Path(request.root)
app = 'ModelArchitecture/App/'
ui = app + 'SessionUIContext.swift'
view = app + 'SessionRootView.swift'
session = 'ModelArchitecture/Features/Session/Session.swift'


def read(path):
    source = (root / path).read_text()
    return re.sub(r'(?m)^\s*//.*$', '', source)


def connect(source, target, relation, path):
    for name in (source, target):
        kind = 'step'
        if name.endswith('Context'):
            kind = 'context'
        elif name.endswith(('View', 'Screen')):
            kind = 'view'
        elif name == 'Session':
            kind = 'container'
        nodes[name] = {'kind': kind, 'label': name}
    edges[f'{source}/{relation}/{target}'] = {
        'from': source, 'to': target, 'kind': relation, 'label': relation,
        'evidence': [{'kind': 'file', 'source': path}],
    }


def transitions(text):
    for method, body in re.findall(r'func (\w+)\([^\n]*\{(.*?)\n  }', text, re.S):
        for state in re.findall(r'authentication = \.(\w+)', body):
            connect(method, state, 'sets', ui)
            for previous in re.findall(r'guard case \.(\w+) = authentication', body):
                connect(previous, method, 'allows', ui)


# Older demo revisions predate SessionUIContext. Do not infer their topology.
if (root / ui).is_file():
    text = read(ui)
    if lens == 'ownership':
        registry = app + 'AppUIContext.swift'
        if 'var sessions: [Session]' in read(registry):
            connect('AppUIContext', 'Session', 'sessions', registry)
        if 'let uiContext: SessionUIContext' in read(session):
            connect('Session', 'SessionUIContext', 'uiContext', session)
        for state, child in re.findall(r'case (\w+)\((\w+UIContext)\)', text):
            connect('SessionUIContext', child, state, ui)
        for field, child in re.findall(r'var (\w+): (\w+UIContext)\? *$', text, re.M):
            connect('SessionUIContext', child, field, ui)
    elif lens == 'context-view':
        body = read(view).split('\n}', 1)[0]
        for field, context in re.findall(r'(?:let|var) (\w+): (\w+UIContext)\b', body):
            connect(context, 'SessionRootView', field, view)
        states = dict(re.findall(r'case (\w+)\((\w+UIContext)\)', text))
        for state, binding, screen, argument in re.findall(
            r'case \.(\w+)\(let (\w+)\):\s*(\w+Screen)\(\s*uiContext: (\w+)', body
        ):
            if state in states and binding == argument:
                connect('SessionRootView', screen, state, view)
                connect(states[state], screen, 'uiContext', view)
    elif lens == 'intent':
        if 'deepLinkParser.intent(for: url)' in text and 'send(intent)' in text:
            connect('URL', 'send', 'parsed intent', ui)
        if 'pendingIntent = intent' in text:
            connect('send', 'pendingIntent', 'defer', ui)
        if 'send(pendingIntent)' in text:
            connect('pendingIntent', 'send', 'replay', ui)
        if re.search(r'func beginClosing\(\) \{[^}]*pendingIntent = nil', text):
            connect('beginClosing', 'pendingIntent', 'discard', ui)
        for intent, tab in re.findall(
            r'case \.(\w+)[^\n]*:\s*guard let tabs = readyTabs else \{ return \}\s*tabs.selectedTab = \.(\w+)', text
        ):
            connect('send', tab, intent, ui)
    elif lens == 'lifetime':
        transitions(text)
        shutdown = read(session).partition('func terminate()')[2]
        previous = 'terminate'
        for call in re.findall(r'(?:uiContext|services)\.(\w+)\(\)', shutdown):
            connect(previous, call, 'next', session)
            previous = call
    else:
        raise ValueError(lens)

result(entities=nodes, relationships=edges)
