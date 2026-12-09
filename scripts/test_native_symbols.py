import pathlib
import tempfile
import unittest
import zipfile

from verify_native_symbols import coverage


class NativeSymbolCoverageTest(unittest.TestCase):
    def test_reports_only_matching_nonempty_metadata(self):
        with tempfile.TemporaryDirectory() as tmp:
            bundle = pathlib.Path(tmp) / "test.aab"
            with zipfile.ZipFile(bundle, "w") as archive:
                archive.writestr("base/lib/arm64-v8a/libfoo.so", b"native")
                archive.writestr("base/lib/x86/libfoo.so", b"native")
                prefix = "BUNDLE-METADATA/com.android.tools.build.debugsymbols/"
                archive.writestr(prefix + "arm64-v8a/libfoo.so.sym", b"symbols")
                archive.writestr(prefix + "x86/libfoo.so.sym", b"")
            libraries, symbols = coverage(bundle)
            self.assertEqual(libraries & symbols, {("arm64-v8a", "libfoo.so")})
            self.assertEqual(libraries - symbols, {("x86", "libfoo.so")})


if __name__ == "__main__":
    unittest.main()
