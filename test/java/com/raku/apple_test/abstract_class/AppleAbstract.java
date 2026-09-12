package com.raku.apple_test.abstract_class;


import com.raku.apple_test.abstract_apple.Abstract;

/**
 * ここは、じっさいにAbstractApple くんをお手本にして、りんごを作るくらすです。
 * お手本は、重さがあったね。りんごをお手本をまねして作るときは、重さをかならずおしえてあげてね。
 * そしたら、
 */
public class AppleAbstract extends Abstract {
    private final String taste; // AppleAbstract くんが、お手本のとおりにりんごを作るときに、「味もあったほうがいいな」って思ったから、味もつけてあげるよ。

    public AppleAbstract(int weight, String taste){
        super(weight); // Abstract くんが、「リンゴにはこれがひつようだ！」としている「重さ」をつけたことを、Abstract くんに教えてあげるよ
        // これで、みんなに「これはりんごだね」とわかってもらえるよ。

        this.taste = taste; // 味もいっしょにつけよう。
    }

    @Override // ちゃんと食べられるリンゴを作ったことを、Abstract くんに教えてあげよう。
    public void eat(){ // りんごを食べた時のようすは、ここで自由にきめていいよ。おいしくても、まずくても、しょっぱくてもいいよ。でも、ちゃんと食べられるようにしようね。
        System.out.println(getWeight() + "g のりんごを食べた。味は" + taste);
    }

    public String getTaste(){
        return taste; // みんなに味を教えてあげたかったら、お手本にはなくても自由にメソッドをつくってもいいよ。
    }
}
