package com.gtafits.app;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.view.Gravity;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.graphics.drawable.GradientDrawable;

public final class SectionTransition extends FrameLayout {
    private final SoundPool soundPool;
    private final int soundId;
    private boolean soundReady;
    private final TextView title;
    private final TextView kicker;
    private boolean animating;

    public SectionTransition(Activity activity) {
        super(activity);
        setVisibility(GONE);
        setAlpha(0f);
        setClickable(true);
        setFocusable(true);
        setBackgroundColor(Color.BLACK);

        soundPool = new SoundPool.Builder().setMaxStreams(1)
            .setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .build();
        soundId = soundPool.load(activity, R.raw.gta_transition, 1);
        soundPool.setOnLoadCompleteListener((pool, sampleId, status) -> {
            if (sampleId == soundId && status == 0) soundReady = true;
        });

        addView(new Backdrop(activity), new LayoutParams(-1, -1));

        FrameLayout textWrap = new FrameLayout(activity);
        LayoutParams wrapParams = new LayoutParams(-1, -2, Gravity.CENTER);
        wrapParams.leftMargin = dp(activity, 28);
        wrapParams.rightMargin = dp(activity, 28);
        addView(textWrap, wrapParams);

        kicker = new TextView(activity);
        kicker.setText("GTA FITS  /  LOS SANTOS");
        kicker.setTextColor(0xFFFFC3D8);
        kicker.setTextSize(12);
        kicker.setLetterSpacing(0.24f);
        kicker.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        kicker.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams kp = new FrameLayout.LayoutParams(-1, dp(activity, 28), Gravity.TOP);
        textWrap.addView(kicker, kp);

        title = new TextView(activity);
        title.setTextColor(Color.WHITE);
        title.setTextSize(38);
        title.setLetterSpacing(0.07f);
        title.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BLACK));
        title.setGravity(Gravity.CENTER);
        title.setShadowLayer(dp(activity, 14), 0, dp(activity, 3), 0xAAE60083);
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-1, dp(activity, 74), Gravity.CENTER);
        tp.topMargin = dp(activity, 24);
        textWrap.addView(title, tp);

        View rule = new View(activity);
        GradientDrawable line = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{0x00FF4DA6, 0xFFFF4DA6, 0xFFFFB14A, 0x00FFB14A});
        line.setCornerRadius(dp(activity, 2));
        rule.setBackground(line);
        FrameLayout.LayoutParams rp = new FrameLayout.LayoutParams(dp(activity, 190), dp(activity, 3), Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
        rp.bottomMargin = dp(activity, 2);
        textWrap.addView(rule, rp);
    }

    public void play(String section) {
        if (animating) {
            animate().cancel();
            clearAnimation();
        }
        title.setText(section);
        setVisibility(VISIBLE);
        setAlpha(0f);
        setScaleX(1.035f);
        setScaleY(1.035f);
        animating = true;
        if (soundReady) soundPool.play(soundId, 0.9f, 0.9f, 1, 0, 1f);
        animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(170)
            .setInterpolator(new AccelerateDecelerateInterpolator()).withEndAction(() ->
                postDelayed(() -> animate().alpha(0f).scaleX(1.025f).scaleY(1.025f)
                    .setDuration(300).setInterpolator(new AccelerateDecelerateInterpolator())
                    .withEndAction(() -> { setVisibility(GONE); animating = false; }).start(), 520)
            ).start();
    }

    private static int dp(Context c, float v) {
        return (int)(v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        soundPool.release();
    }

    private static final class Backdrop extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Backdrop(Context c) { super(c); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w=getWidth(), h=getHeight();
            paint.setShader(new LinearGradient(0,0,w,h,
                new int[]{0xFF180B35,0xFF6A145C,0xFFE43D76,0xFFFF8A43,0xFF241044},
                new float[]{0f,0.34f,0.58f,0.78f,1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0,0,w,h,paint);
            paint.setShader(null);
            paint.setColor(0x55FFB34F);
            canvas.drawCircle(w*0.79f,h*0.34f,w*0.34f,paint);
            paint.setColor(0xAA1A092C);
            canvas.drawRect(0,h*0.72f,w,h,paint);
            paint.setColor(0x44FFFFFF);
            paint.setStrokeWidth(dp(getContext(),1));
            for(int i=0;i<7;i++){
                float y=h*(0.18f+i*0.095f);
                canvas.drawLine(w*0.08f,y,w*0.92f,y-w*0.16f,paint);
            }
            paint.setColor(0xFFFFC3D8);
            paint.setStrokeWidth(dp(getContext(),2));
            canvas.drawLine(w*0.12f,h*0.68f,w*0.88f,h*0.68f,paint);
        }
        private static int dp(Context c,float v){return (int)(v*c.getResources().getDisplayMetrics().density+0.5f);}
    }
}