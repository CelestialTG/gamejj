// Юнит-тесты портируемого ядра. Сборка и запуск: см. run_tests.sh
#include <cassert>
#include <cstdio>
#include <string>

#include "../src/core.h"

using namespace so2;

static int g_fail = 0;

#define CHECK(cond)                                                          \
    do {                                                                     \
        if (!(cond)) {                                                       \
            std::printf("FAIL %s:%d: %s\n", __FILE__, __LINE__, #cond);      \
            ++g_fail;                                                        \
        }                                                                    \
    } while (0)

static void test_parse_list2_basic() {
    // Настоящий формат ldconsole list2: 10 полей.
    const std::string text =
        "0,LDPlayer,1245420,1245420,1,3344,8820,1280,720,240\r\n"
        "1,Second,0,0,0,0,0,1600,900,320\r\n"
        "\r\n";
    auto v = parse_list2(text);
    CHECK(v.size() == 2);
    if (v.size() != 2) return;
    CHECK(v[0].index == 0);
    CHECK(v[0].title == "LDPlayer");
    CHECK(v[0].running == true);
    CHECK(v[0].pid == 3344);
    CHECK(v[0].vbox_pid == 8820);
    CHECK(v[0].width == 1280 && v[0].height == 720 && v[0].dpi == 240);
    CHECK(v[0].top_hwnd == 1245420);
    CHECK(v[1].index == 1);
    CHECK(v[1].title == "Second");
    CHECK(v[1].running == false);
    CHECK(v[1].pid == 0 && v[1].vbox_pid == 0);
    CHECK(v[1].width == 1600 && v[1].height == 900 && v[1].dpi == 320);
}

static void test_parse_list2_title_with_commas() {
    const std::string line = "13,My, Weird, Name,999,999,1,123,456,1600,900,240";
    Instance in;
    CHECK(parse_list2_line(line, in));
    CHECK(in.index == 13);
    CHECK(in.title == "My, Weird, Name");
    CHECK(in.pid == 123);
    CHECK(in.vbox_pid == 456);
    CHECK(in.width == 1600 && in.height == 900 && in.dpi == 240);
}

static void test_parse_list2_garbage() {
    Instance in;
    CHECK(!parse_list2_line("", in));
    CHECK(!parse_list2_line("hello world", in));
    CHECK(!parse_list2_line("0,only,three,fields", in));
    // Строка-сентинел из list3 (рабочий стол) не должна ломать парсер.
    CHECK(!parse_list2_line("99999,desktop,0,0", in));
    // Нечисловые хвосты отбрасываются.
    CHECK(!parse_list2_line("0,X,0,0,1,abc,0,0,0,240", in));
}

static void test_ini() {
    const std::string src =
        "# comment\r\n"
        "ldconsole=C:\\LDPlayer\\LDPlayer14\\ldconsole.exe\r\n"
        "index=0\r\n"
        ";\r\n"
        "profile=auto\r\n";
    IniFile f = IniFile::parse(src);
    CHECK(f.get("ldconsole") == "C:\\LDPlayer\\LDPlayer14\\ldconsole.exe");
    CHECK(f.get("index") == "0");
    CHECK(f.get("profile") == "auto");
    CHECK(f.get("missing", "def") == "def");
    CHECK(f.has("index"));
    CHECK(!f.has("nope"));

    f.set("index", "3");
    CHECK(f.get("index") == "3");
    f.set("newkey", "v");
    CHECK(f.get("newkey") == "v");
    f.remove("profile");
    CHECK(!f.has("profile"));

    // Комментарии и порядок должны сохраниться после dump/parse.
    IniFile g = IniFile::parse(f.dump());
    CHECK(g.get("index") == "3");
    CHECK(g.get("newkey") == "v");
    CHECK(g.get("ldconsole") == "C:\\LDPlayer\\LDPlayer14\\ldconsole.exe");
    CHECK(g.get("profile", "gone") == "gone");
    CHECK(g.dump().find("# comment") != std::string::npos);
}

static void test_ini_values_with_equals() {
    IniFile f = IniFile::parse("args=--a=1 --b=2\nkey = value \n");
    CHECK(f.get("args") == "--a=1 --b=2");
    CHECK(f.get("key") == "value");
}

static void test_profiles() {
    Profile p;
    CHECK(named_profile("AUTO", 16, 32000, p));
    CHECK(p.cpu == 4 && p.memory_mb == 4096);
    CHECK(p.width == 0 && p.height == 0);  // сильной машине разрешение не трогаем

    CHECK(named_profile("auto", 8, 8000, p));
    CHECK(p.cpu == 4 && p.memory_mb == 2048);
    CHECK(p.width == 0);

    CHECK(named_profile("auto", 4, 6000, p));
    CHECK(p.cpu == 2 && p.memory_mb == 1536);
    CHECK(p.width == 1280 && p.height == 720 && p.dpi == 240);

    CHECK(named_profile("auto", 2, 3000, p));
    CHECK(p.cpu == 2 && p.memory_mb == 1024);
    CHECK(p.width == 1280 && p.height == 720);

    CHECK(named_profile("fps", 8, 16000, p));
    CHECK(p.cpu == 4 && p.memory_mb == 4096 && p.width == 1280 && p.height == 720);

    CHECK(named_profile("fps", 8, 4000, p));
    CHECK(p.memory_mb == 2048);

    CHECK(named_profile("weak", 16, 32000, p));
    CHECK(p.cpu == 2 && p.memory_mb == 1024);

    CHECK(named_profile("quality", 16, 32000, p));
    CHECK(p.cpu == 4 && p.memory_mb == 4096 && p.width == 1920 && p.height == 1080 && p.dpi == 320);

    CHECK(!named_profile("bogus", 8, 8000, p));
}

static void test_modify_args() {
    Profile p = make_profile("t", 4, 4096, 1280, 720, 240);
    const std::string a = build_modify_args(2, p);
    CHECK(a == "--index 2 --cpu 4 --memory 4096 --resolution 1280,720,240");

    Profile empty;
    CHECK(build_modify_args(0, empty).empty());

    Profile only_cpu;
    only_cpu.cpu = 2;
    CHECK(build_modify_args(0, only_cpu) == "--index 0 --cpu 2");

    // Некорректные значения отбрасываются, а не уходят в ldconsole.
    Profile bad;
    bad.cpu = 9;
    bad.memory_mb = 12345;
    bad.width = 100;
    bad.height = 100;
    bad.dpi = 10;
    CHECK(build_modify_args(0, bad).empty());
}

static void test_resolution() {
    int w = 1281, h = 721, dpi = 240;
    CHECK(normalize_resolution(w, h, dpi));
    CHECK(w == 1280 && h == 720);
    w = 100;  // слишком мало
    CHECK(!normalize_resolution(w, h, dpi));
    w = 1280;
    dpi = 50;
    CHECK(!normalize_resolution(w, h, dpi));
}

static void test_helpers() {
    CHECK(trim("  a b \r\n") == "a b");
    CHECK(to_lower("AbC") == "abc");
    long long v = 0;
    CHECK(parse_int("42", v) && v == 42);
    CHECK(parse_int(" -7 ", v) && v == -7);
    CHECK(!parse_int("4x", v));
    CHECK(!parse_int("", v));
    CHECK(!parse_int("99999999999999999999", v));
}

int main() {
    test_parse_list2_basic();
    test_parse_list2_title_with_commas();
    test_parse_list2_garbage();
    test_ini();
    test_ini_values_with_equals();
    test_profiles();
    test_modify_args();
    test_resolution();
    test_helpers();
    if (g_fail == 0) {
        std::printf("ALL TESTS PASSED\n");
        return 0;
    }
    std::printf("%d TEST(S) FAILED\n", g_fail);
    return 1;
}
