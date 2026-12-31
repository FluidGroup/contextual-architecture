"""Combine the built-in Projections exports with local, pinned mu-ui assets."""
import argparse
import base64
import gzip
import json
import re
import subprocess
import tempfile
from pathlib import Path

MU_REV = '87e730713148ef81f3d42b17759e70da1993b822'
WEB = 'plugins/mu-design-system/skills/mu-design-system/assets/web/'
VIEWS = ['ownership', 'context-view', 'intent', 'lifetime']


def frame_assets(repo):
    def read(path):
        return subprocess.check_output(
            ['git', '-C', str(repo), 'show', f'{MU_REV}:{path}']
        ).decode()

    parts = ['entries/button/ActionButton', 'entries/filter-chips/FilterChips',
             'entries/segmented/SegmentedControl']
    scripts = ['tokens', 'semantics', 'properties', 'vendor/ui-sdk', 'DesignPlayground']
    notices = [read('LICENSE'), read(WEB + 'vendor/ui-sdk-license.txt')]
    tags = ['<!--\n' + notice + '\n-->' for notice in notices]
    for part in parts:
        tags.append('<style>' + read(WEB + part + '.css') + '</style>')
    for script in scripts + parts:
        source = read(WEB + script + '.js').replace('</script', r'<\/script')
        tags.append('<script>' + source + '</script>')
    return '\n'.join(tags)


PR_LIMIT = 16 * 1024 * 1024


def pack(pages):
    """Share long inline assets without parsing or altering the native viewer."""
    indices = {}
    chunks = []

    def index(part):
        if part not in indices:
            indices[part] = len(chunks)
            data = gzip.compress(part, compresslevel=3, mtime=0)
            chunks.append(base64.b64encode(data).decode('ascii'))
        return indices[part]

    # Projections embeds its engine, styles and scripts as base64 strings.
    # Split only at ASCII boundaries so each piece is independently UTF-8.
    asset = re.compile(rb'([A-Za-z0-9+/=_-]{8192,})')
    layout = {key: [index(part) for part in asset.split(page) if part]
              for key, page in pages.items()}
    return dict(pages=layout, chunks=chunks)


def export(args, folder):
    pages = {}
    for view in VIEWS:
        commands = {'show': [args.head]}
        if args.base:
            commands['compare'] = [f'{args.base}..{args.head}']
        for mode, revisions in commands.items():
            path = folder / f'{view}-{mode}.html'
            command = ['projections', mode, *revisions, '-p', view,
                       '--definition-revision', 'working-tree',
                       '--pr-artifact' if args.pr_artifact else '--html', str(path)]
            if args.trust:
                command.append('--trust')
            subprocess.run(command, check=True, stdout=subprocess.DEVNULL)
            pages[f'{view}-{mode}'] = path.read_bytes()
    return pack(pages)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--mu-ui', required=True, type=Path, help='Local mu-ui Git clone')
    parser.add_argument('--base', help='Include comparisons against this commit')
    parser.add_argument('--head', default='working-tree')
    parser.add_argument('--trust', action='store_true', help='Run reviewed project extractors')
    parser.add_argument('--pr-artifact', action='store_true',
                        help='Use GitHub PR viewers and enforce the 16 MiB limit')
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    if args.output.exists():
        parser.error('Choose a new output file')
    template = Path(__file__).resolve().parents[1] / 'assets' / 'frame.html'
    html = template.read_text().replace('<!-- mu-ui -->', frame_assets(args.mu_ui))
    with tempfile.TemporaryDirectory() as folder:
        pages = export(args, Path(folder))
    config = dict(base=args.base, head=args.head, **pages)
    payload = json.dumps(config).replace('<', r'\u003c')
    result = html.replace('/* review data */', payload).encode('utf-8')
    if args.pr_artifact and len(result) > PR_LIMIT:
        parser.error(f'PR artifact exceeds 16 MiB ({len(result)} bytes). Reduce the scope or omit --base.')
    with args.output.open('xb') as output:
        output.write(result)


if __name__ == '__main__':
    main()
