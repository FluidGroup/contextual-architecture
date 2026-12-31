"""Run from the repo root after reviewing .github/projections/demo.py."""
import json
import subprocess
import unittest


def edges(view):
    output = subprocess.check_output(
        ['projections', 'show', '-p', view, '--trust', '--json']
    )
    graph = json.loads(output)['extraction']
    return {(e['from'], e['kind'], e['to']) for e in graph['relationships']}


class SessionGraphs(unittest.TestCase):
    def test_owner_is_not_the_selected_screen(self):
        graph = edges('ownership')
        self.assertIn(('Session', 'uiContext', 'SessionUIContext'), graph)
        self.assertNotIn(('AppUIContext', 'selectedSession', 'Session'), graph)

    def test_arguments_belong_to_the_correct_screen(self):
        graph = edges('context-view')
        self.assertIn(('SignInUIContext', 'uiContext', 'SignInScreen'), graph)
        self.assertIn(('SignedInUIContext', 'uiContext', 'SignedInScreen'), graph)
        self.assertNotIn(('AnnouncementUIContext', 'uiContext', 'SessionRootView'), graph)

    def test_pending_route(self):
        graph = edges('intent')
        self.assertIn(('pendingIntent', 'replay', 'send'), graph)
        self.assertIn(('beginClosing', 'discard', 'pendingIntent'), graph)
        self.assertIn(('send', 'openConversation', 'messages'), graph)

    def test_retirement_order(self):
        graph = edges('lifetime')
        steps = ['terminate', 'beginClosing', 'retire', 'drainAndClose', 'finishClosing']
        for start, end in zip(steps, steps[1:]):
            self.assertIn((start, 'next', end), graph)


if __name__ == '__main__':
    unittest.main()
