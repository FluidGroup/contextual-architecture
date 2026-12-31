"""Combine the built-in Projections exports with local, pinned mu-ui assets."""
import argparse
import base64
import gzip
import json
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


def export(args, folder):
    pages = {}
    for view in VIEWS:
        commands = {'show': [args.head]}
        if args.base:
            commands['compare'] = [f'{args.base}..{args.head}']
        for mode, revisions in commands.items():
            path = folder / f'{view}-{mode}.html'
            command = ['projections', mode, *revisions, '-p', view,
                       '--definition-revision', 'working-tree', '--html', str(path)]
            if args.trust:
                command.append('--trust')
            subprocess.run(command, check=True, stdout=subprocess.DEVNULL)
            data = gzip.compress(path.read_bytes(), compresslevel=3, mtime=0)
            pages[f'{view}-{mode}'] = base64.b64encode(data).decode()
    return pages


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--mu-ui', required=True, type=Path, help='Local mu-ui Git clone')
    parser.add_argument('--base', help='Include comparisons against this commit')
    parser.add_argument('--head', default='working-tree')
    parser.add_argument('--trust', action='store_true', help='Run reviewed project extractors')
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    if args.output.exists():
        parser.error('Choose a new output file')
    template = Path(__file__).resolve().parents[1] / 'assets' / 'frame.html'
    html = template.read_text().replace('<!-- mu-ui -->', frame_assets(args.mu_ui))
    with tempfile.TemporaryDirectory() as folder:
        pages = export(args, Path(folder))
    config = dict(base=args.base, head=args.head, pages=pages)
    payload = json.dumps(config).replace('<', r'\u003c')
    with args.output.open('x', encoding='utf-8') as output:
        output.write(html.replace('/* review data */', payload))


if __name__ == '__main__':
    main()
