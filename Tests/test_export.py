import base64
import gzip
import importlib.util
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

SKILL = Path(__file__).resolve().parents[1] / (
    'plugins/swiftui-contextual-architecture/skills/contextual-projections'
)
spec = importlib.util.spec_from_file_location('export', SKILL / 'scripts/export.py')
export = importlib.util.module_from_spec(spec)
spec.loader.exec_module(export)


class ReviewExport(unittest.TestCase):
    def test_shared_assets_round_trip(self):
        asset = b'H4sI' + b'a' * 9000
        pages = {'show': '所有'.encode() + asset + b'</script>',
                 'compare': b'<script>' + asset + b'!' + asset}
        packed = export.pack(pages)
        parts = [gzip.decompress(base64.b64decode(c)) for c in packed['chunks']]
        self.assertEqual(parts.count(asset), 1)
        for key, page in pages.items():
            self.assertEqual(b''.join(parts[i] for i in packed['pages'][key]), page)

    def test_native_flags_and_size_limit(self):
        def render(command, **kwargs):
            Path(command[-1]).write_bytes(b'<html>test</html>')

        with tempfile.TemporaryDirectory() as tmp, patch.object(export, 'frame_assets', return_value=''), \
                patch.object(export.subprocess, 'run', side_effect=render) as run, \
                patch.object(export, 'PR_LIMIT', 10):
            path = Path(tmp) / 'review.html'
            args = ['export.py', '--mu-ui', tmp, '--base', 'HEAD', str(path)]
            with patch.object(sys, 'argv', args + ['--pr-artifact']), self.assertRaises(SystemExit):
                export.main()
            self.assertFalse(path.exists())
            self.assertEqual(run.call_count, 8)
            self.assertTrue(all('--pr-artifact' in c.args[0] for c in run.call_args_list))
            run.reset_mock()
            with patch.object(sys, 'argv', args):
                export.main()
            self.assertTrue(path.exists())
            self.assertTrue(all('--html' in c.args[0] for c in run.call_args_list))


if __name__ == '__main__':
    unittest.main()
