// Draws the test sheet with the text engines of Windows.
//
//     sheet.exe rows.txt fonts\ttf out
//
// out\directwrite.png   DirectWrite, which newer programs use
// out\uniscribe.png     Uniscribe, which the text fields of older programs use, such as Notepad
// out\gdi.png           TextOut of GDI, the oldest way
#ifndef UNICODE
#define UNICODE
#endif
#define NOMINMAX
#include <windows.h>
#include <d2d1.h>
#include <dwrite_3.h>
#include <usp10.h>
#include <wincodec.h>
#include <wrl/client.h>

#include <cstdio>
#include <cstdlib>
#include <fstream>
#include <sstream>
#include <string>
#include <vector>

using Microsoft::WRL::ComPtr;

constexpr int ROW = 120, COLUMN = 400, SIZE_OF_TEXT = 64, LEFT = 40, BASELINE = 88;
const std::wstring TEXTS[] = {L"MOJiLM", L"MOJi\u034FLM"};

struct Row {
    std::wstring family, file;
    bool bold;
};

void need(HRESULT result, const char* what) {
    if (SUCCEEDED(result)) return;
    std::printf("%s failed: 0x%08lx\n", what, static_cast<unsigned long>(result));
    std::exit(1);
}

std::wstring wide(const std::string& text) {
    std::wstring out(MultiByteToWideChar(CP_UTF8, 0, text.c_str(), -1, nullptr, 0), L'\0');
    MultiByteToWideChar(CP_UTF8, 0, text.c_str(), -1, out.data(), static_cast<int>(out.size()));
    out.pop_back();
    return out;
}

std::vector<Row> read(const std::wstring& path) {
    std::ifstream in(path.c_str());
    std::vector<Row> rows;
    for (std::string line; std::getline(in, line);) {
        if (!line.empty() && line.back() == '\r') line.pop_back();
        if (line.empty()) continue;
        std::vector<std::string> parts;
        std::stringstream rest(line);
        for (std::string part; std::getline(rest, part, '\t');) parts.push_back(part);
        rows.push_back({wide(parts[0]), wide(parts[2]), parts[1] == "Bold"});
    }
    return rows;
}

void save(IWICImagingFactory* imaging, IWICBitmapSource* picture, const std::wstring& path) {
    ComPtr<IWICStream> stream;
    ComPtr<IWICBitmapEncoder> encoder;
    ComPtr<IWICBitmapFrameEncode> frame;
    need(imaging->CreateStream(&stream), "stream");
    need(stream->InitializeFromFilename(path.c_str(), GENERIC_WRITE), "file");
    need(imaging->CreateEncoder(GUID_ContainerFormatPng, nullptr, &encoder), "encoder");
    need(encoder->Initialize(stream.Get(), WICBitmapEncoderNoCache), "encoder start");
    need(encoder->CreateNewFrame(&frame, nullptr), "frame");
    need(frame->Initialize(nullptr), "frame start");
    UINT width, height;
    need(picture->GetSize(&width, &height), "size");
    need(frame->SetSize(width, height), "frame size");
    WICPixelFormatGUID format = GUID_WICPixelFormat24bppBGR;
    need(frame->SetPixelFormat(&format), "format");
    need(frame->WriteSource(picture, nullptr), "pixels");
    need(frame->Commit(), "frame end");
    need(encoder->Commit(), "encoder end");
}

void directwrite(const std::vector<Row>& rows, const std::wstring& fonts, IWICImagingFactory* imaging, const std::wstring& out) {
    ComPtr<IDWriteFactory5> write;
    need(DWriteCreateFactory(DWRITE_FACTORY_TYPE_SHARED, __uuidof(IDWriteFactory5),
                             reinterpret_cast<IUnknown**>(write.GetAddressOf())), "DirectWrite");
    ComPtr<IDWriteFontSetBuilder1> builder;
    need(write->CreateFontSetBuilder(&builder), "font set");
    for (const Row& row : rows) {
        if (row.file.empty()) continue;
        ComPtr<IDWriteFontFile> file;
        need(write->CreateFontFileReference((fonts + L"\\" + row.file).c_str(), nullptr, &file), "font file");
        need(builder->AddFontFile(file.Get()), "add font");
    }
    ComPtr<IDWriteFontSet> set;
    ComPtr<IDWriteFontCollection1> ours;
    need(builder->CreateFontSet(&set), "finish font set");
    need(write->CreateFontCollectionFromFontSet(set.Get(), &ours), "collection");

    const UINT width = 2 * COLUMN, height = static_cast<UINT>(rows.size()) * ROW;
    ComPtr<ID2D1Factory> drawing;
    ComPtr<IWICBitmap> bitmap;
    ComPtr<ID2D1RenderTarget> target;
    ComPtr<ID2D1SolidColorBrush> black;
    need(D2D1CreateFactory(D2D1_FACTORY_TYPE_SINGLE_THREADED, drawing.GetAddressOf()), "Direct2D");
    need(imaging->CreateBitmap(width, height, GUID_WICPixelFormat32bppPBGRA, WICBitmapCacheOnLoad, &bitmap), "bitmap");
    need(drawing->CreateWicBitmapRenderTarget(
             bitmap.Get(),
             D2D1::RenderTargetProperties(D2D1_RENDER_TARGET_TYPE_DEFAULT,
                                          D2D1::PixelFormat(DXGI_FORMAT_B8G8R8A8_UNORM, D2D1_ALPHA_MODE_PREMULTIPLIED), 96, 96),
             &target), "target");
    target->SetTextAntialiasMode(D2D1_TEXT_ANTIALIAS_MODE_GRAYSCALE);
    need(target->CreateSolidColorBrush(D2D1::ColorF(D2D1::ColorF::Black), &black), "brush");
    target->BeginDraw();
    target->Clear(D2D1::ColorF(D2D1::ColorF::White));
    for (size_t at = 0; at < rows.size(); at++) {
        const Row& row = rows[at];
        ComPtr<IDWriteTextFormat> format;
        need(write->CreateTextFormat(row.family.c_str(), row.file.empty() ? nullptr : ours.Get(),
                                     row.bold ? DWRITE_FONT_WEIGHT_BOLD : DWRITE_FONT_WEIGHT_NORMAL, DWRITE_FONT_STYLE_NORMAL,
                                     DWRITE_FONT_STRETCH_NORMAL, SIZE_OF_TEXT, L"en-us", &format), "text format");
        for (int side = 0; side < 2; side++) {
            ComPtr<IDWriteTextLayout> layout;
            need(write->CreateTextLayout(TEXTS[side].c_str(), static_cast<UINT32>(TEXTS[side].size()), format.Get(), 5000, 5000, &layout), "layout");
            DWRITE_LINE_METRICS line[4];
            UINT32 lines = 0;
            need(layout->GetLineMetrics(line, 4, &lines), "line");
            const float y = static_cast<float>(at * ROW + BASELINE) - line[0].baseline;
            target->DrawTextLayout(D2D1::Point2F(static_cast<float>(side * COLUMN + LEFT), y), layout.Get(), black.Get(),
                                   D2D1_DRAW_TEXT_OPTIONS_ENABLE_COLOR_FONT);
        }
    }
    need(target->EndDraw(), "drawing");
    save(imaging, bitmap.Get(), out + L"\\directwrite.png");
}

void old_ways(const std::vector<Row>& rows, const std::wstring& fonts, IWICImagingFactory* imaging, const std::wstring& out) {
    for (const Row& row : rows)
        if (!row.file.empty() && !AddFontResourceExW((fonts + L"\\" + row.file).c_str(), FR_PRIVATE, nullptr))
            std::printf("not loaded: %ls\n", row.file.c_str());
    const int width = 2 * COLUMN, height = static_cast<int>(rows.size()) * ROW;
    for (const bool uniscribe : {false, true}) {
        BITMAPINFO info = {};
        info.bmiHeader = {sizeof(BITMAPINFOHEADER), width, -height, 1, 32, BI_RGB, 0, 0, 0, 0, 0};
        void* pixels = nullptr;
        HDC paper = CreateCompatibleDC(nullptr);
        HBITMAP bitmap = CreateDIBSection(paper, &info, DIB_RGB_COLORS, &pixels, nullptr, 0);
        SelectObject(paper, bitmap);
        PatBlt(paper, 0, 0, width, height, WHITENESS);
        SetBkMode(paper, TRANSPARENT);
        SetTextAlign(paper, TA_BASELINE | TA_LEFT);
        for (size_t at = 0; at < rows.size(); at++) {
            const Row& row = rows[at];
            HFONT font = CreateFontW(-SIZE_OF_TEXT, 0, 0, 0, row.bold ? FW_BOLD : FW_NORMAL, 0, 0, 0, DEFAULT_CHARSET,
                                     OUT_DEFAULT_PRECIS, CLIP_DEFAULT_PRECIS, ANTIALIASED_QUALITY, DEFAULT_PITCH, row.family.c_str());
            HGDIOBJ before = SelectObject(paper, font);
            wchar_t face[LF_FACESIZE] = {};
            GetTextFaceW(paper, LF_FACESIZE, face);
            if (row.family != face) std::printf("%ls was replaced by %ls\n", row.family.c_str(), face);
            TEXTMETRICW heights;
            GetTextMetricsW(paper, &heights);
            for (int side = 0; side < 2; side++) {
                const std::wstring& text = TEXTS[side];
                const int x = side * COLUMN + LEFT, y = static_cast<int>(at) * ROW + BASELINE;
                const int length = static_cast<int>(text.size());
                if (!uniscribe) {
                    TextOutW(paper, x, y, text.c_str(), length);
                    continue;
                }
                SCRIPT_STRING_ANALYSIS made = nullptr;
                need(ScriptStringAnalyse(paper, text.c_str(), length, 2 * length + 16, -1, SSA_GLYPHS | SSA_FALLBACK, 0, nullptr,
                                         nullptr, nullptr, nullptr, nullptr, &made), "Uniscribe");
                SetTextAlign(paper, TA_TOP | TA_LEFT);
                need(ScriptStringOut(made, x, y - heights.tmAscent, 0, nullptr, 0, 0, FALSE), "Uniscribe drawing");
                SetTextAlign(paper, TA_BASELINE | TA_LEFT);
                ScriptStringFree(&made);
            }
            SelectObject(paper, before);
            DeleteObject(font);
        }
        GdiFlush();
        ComPtr<IWICBitmap> picture;
        need(imaging->CreateBitmapFromMemory(width, height, GUID_WICPixelFormat32bppBGR, width * 4, width * 4 * height,
                                             static_cast<BYTE*>(pixels), &picture), "picture");
        save(imaging, picture.Get(), out + (uniscribe ? L"\\uniscribe.png" : L"\\gdi.png"));
        DeleteDC(paper);
        DeleteObject(bitmap);
    }
}

int wmain(int count, wchar_t** given) {
    if (count < 4) return 2;
    need(CoInitializeEx(nullptr, COINIT_MULTITHREADED), "COM");
    {
        ComPtr<IWICImagingFactory> imaging;
        need(CoCreateInstance(CLSID_WICImagingFactory, nullptr, CLSCTX_INPROC_SERVER, IID_PPV_ARGS(&imaging)), "imaging");
        const std::vector<Row> rows = read(given[1]);
        directwrite(rows, given[2], imaging.Get(), given[3]);
        old_ways(rows, given[2], imaging.Get(), given[3]);
    }
    CoUninitialize();
    std::printf("done\n");
    return 0;
}
