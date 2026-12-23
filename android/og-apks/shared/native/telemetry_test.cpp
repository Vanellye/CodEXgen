#include "telemetry.hpp"
#include <array>
#include <cassert>

int main() {
    using namespace yoro::telemetry;
    LocalDiagnostics bridge;
    std::array<Event, LocalDiagnostics::Capacity> events{};

    bridge.record(EventKind::ActivityStart, 1);
    assert(!bridge.enabled());
    assert(bridge.snapshot(events.data(), events.size()) == 0);

    bridge.set_user_opt_in(true);
    assert(bridge.enabled());
    bridge.record(EventKind::ActivityStart, 10);
    bridge.record(EventKind::ActivityResume, 20);
    assert(bridge.snapshot(events.data(), events.size()) == 2);
    assert(events[0].monotonic_ns == 10);
    assert(events[1].kind == EventKind::ActivityResume);

    for (uint64_t i = 0; i < LocalDiagnostics::Capacity + 10; ++i)
        bridge.record(EventKind::WindowReady, 100 + i);
    assert(bridge.snapshot(events.data(), events.size()) == events.size());
    assert(events.front().monotonic_ns == 110);
    assert(events.back().monotonic_ns == 100 + LocalDiagnostics::Capacity + 9);

    bridge.set_user_opt_in(false);
    assert(!bridge.enabled());
    assert(bridge.snapshot(events.data(), events.size()) == 0);
    bridge.record(EventKind::ActivityStop, 9999);
    assert(bridge.snapshot(events.data(), events.size()) == 0);
    return 0;
}
