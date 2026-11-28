// Local OCR of a screenshot via macOS Vision (no network, no credits).
// clang -fobjc-arc -framework Foundation -framework Vision -framework AppKit -o /tmp/ocr /tmp/ocr.m
#import <Foundation/Foundation.h>
#import <Vision/Vision.h>
#import <AppKit/AppKit.h>

int main(int argc, char **argv) {
    @autoreleasepool {
        if (argc < 2) { fprintf(stderr, "usage: ocr <image>\n"); return 2; }
        NSString *path = [NSString stringWithUTF8String:argv[1]];
        NSImage *img = [[NSImage alloc] initWithContentsOfFile:path];
        if (!img) { fprintf(stderr, "cannot read %s\n", argv[1]); return 3; }
        CGImageRef cg = [img CGImageForProposedRect:NULL context:nil hints:nil];
        size_t W = CGImageGetWidth(cg), H = CGImageGetHeight(cg);

        VNRecognizeTextRequest *req = [[VNRecognizeTextRequest alloc] init];
        req.recognitionLevel = VNRequestTextRecognitionLevelAccurate;
        req.usesLanguageCorrection = YES;
        VNImageRequestHandler *handler = [[VNImageRequestHandler alloc] initWithCGImage:cg options:@{}];
        NSError *err = nil;
        if (![handler performRequests:@[req] error:&err]) {
            fprintf(stderr, "ocr failed: %s\n", err.localizedDescription.UTF8String);
            return 4;
        }
        printf("image %zux%zu\n", W, H);
        for (VNRecognizedTextObservation *obs in req.results) {
            VNRecognizedText *t = [[obs topCandidates:1] firstObject];
            if (!t) continue;
            CGRect b = obs.boundingBox;
            int x = (int)(b.origin.x * W);
            int y = (int)((1.0 - b.origin.y - b.size.height) * H);
            int w = (int)(b.size.width * W);
            int h = (int)(b.size.height * H);
            printf("[%d,%d %dx%d] %s\n", x, y, w, h, t.string.UTF8String);
        }
    }
    return 0;
}
