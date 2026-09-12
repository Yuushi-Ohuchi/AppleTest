/**
 * ここでは、”メソッド”の、別の形を教えてあげるよ。
 */


package com.raku.apple_test.furtherFunctional.basic;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Scanner;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class MainFunction {

    static Scanner sc = new Scanner(System.in);
    static List<Apple> appleList = new ArrayList<>();


    /**
     * Function<AppleAbstract, String> くんは、「りんごを一つ、ぼくにわたして。そしたら、そのりんごの説明をしてあげる。」といっているよ。
     * リンゴが入ったら、 apple -> 「"AppleAbstract name: " + apple.getName() +...」 のように、りんごのことを調べて、最後にはせつめいをしてくれるよ。
     * 教えてほしいときは、toDescription.apply(きみの、説明を知りたいリンゴ) のようにしてFunction<AppleAbstract, String> くんに教えてあげてね。
     * <p>
     * ちなみに、Function くんは、
     * <p>
     *        Function<Function君にわたす入口。  ,   Function君が、君が渡したものを使って何かした後、それを君にお返しする出口。>
     * <p>
     * 今回は入口がApple くんで、出口がString くんだよ。
     * <p>
     * もっと知りたい：
     * Function<AppleAbstract, String> くんは、「入口からりんごをわたすと、りんごの中身を調べて、出口で君に説明を返す」っていうことになるよ。
     **/
    static Function<Apple, String> toDescription = apple ->
            "AppleAbstract name: " + apple.getName()
                    + ", color: " + apple.getColor()
                    + ", id: " + apple.getId();

    /**
     * Consumer<List<AppleAbstract>> くんは、「リンゴが入っているかご（List<AppleAbstract>）をぼくにわたして。
     * そしたら、ぼくがそのあとリスト内のりんごのid を全部足して、みんなに教えてあげる。」といっているよ。
     * <p>
     * りんごの入った籠を渡したら、りんごのかごから一個ずつりんごをとりだして、ID を取り出してどんどん足していくよ。
     * 全部足し終わったら、IDの合計を教えてあげるよ。
     * 教えてほしいときは、sumIds.accept(きみの、IDを全部足してほしいリンゴの入ったかご) のようにしてConsumer<List<AppleAbstract>> くんに教えてあげてね。
     * <p>
     * ちなみに、Consumer くんは、
     * <p>
     *        Consumer<Consumer君にわたす入口。>
     * <p>
     * 今回は入口がList<AppleAbstract> くんだよ。
     * <p>
     * もっと知りたい：
     * Consumer<List<AppleAbstract>> くんは、「入口からリンゴの入ったかごをわたすと、かごの中身を調べて、みんなに教えてあげる。みんなに教えるのも自分でやるから、
     * 君に渡すものはないから出口は無い」っていうことになるよ。
     **/
    static Consumer<List<Apple>> sumIds = apples -> {
        int total = apples.stream().mapToInt(Apple::getId).sum();
        System.out.println("Sum of IDs: " + total);
    };

    /**
     * Predicate<Integer> くんは、「数字を渡して。そしたら、りんごの籠の中に入っているりんごと少なくとも一つは一緒かを調べてあげる。」といっているよ。
     * あっているか教えてほしいときは、idExists.test(数字) のようにしてPredicate<Integer> 君にわたしてあげてね。
     * <p>
     * ちなみに、Predicate くんは、
     * <p>
     *      Predicate<Predicate 君にわたす入口。>
     * <p>
     * 今回は入口がInteger（数字）くんだよ。
     * <p>
     * もっと知りたい：
     * 入り口でPredicate くんに数字を渡してあげたら、Predicate 君が「その数字をid にしているりんごはあるかな？」と
     * 調べてくれて、出口で「そのりんごはあったよ／ そのりんごはなかったよ（真偽値（true か false））」を返してくれるよ。
     */
    static Predicate<Integer> idExists = id -> appleList.stream().anyMatch(apple -> apple.getId() == id);

    /**
     * Supplier<AppleAbstract>くんは、
     * 「ぼくを呼んでみて。そしたら、新しいりんごを作ってあげる。」
     * と言っているよ。
     * りんごを新しく作りたいときは、appleSupplier.get() と呼んでみよう。
     * <p>
     * ちなみに、Supplier くんは、
     * <p>
     *      Supplier<AppleAbstract>
     * <p>
     * 今回は出口がApple （AppleAbstract）くんだよ。
     * <p>
     * もっと知りたい：
     * 今回は、君が何かを渡す入口はないよ。
     * Supplierくんを呼ぶと、自分で新しいりんごを作って、
     * 出口から君に渡してくれるよ。
     */
    static Supplier<Apple> appleSupplier = Apple::new;

    public static void main(String[] args) {
        initialRegister();

        System.out.println("Do you want to register a new apple? (Y/N)");
        if (yesOrNo()) {
            register();
        } else System.out.println("\nSkipped registration.");

        boolean hasSelected = false;
        Apple selectedApple = null;

        label:
        while (true) {
            if (!hasSelected) {
                System.out.println("""
                        Next,\s
                        which one do you want to eat? Choose color and I'll give you same one.\
                        
                        if you want to know the all apples, pls text "list" .""");

                String selectedColor = sc.nextLine();
                if (appleList.stream().anyMatch(apple -> apple.getColor().equals(selectedColor.toLowerCase()))) {
                    selectedApple = appleList.stream().filter(apple -> apple.getColor().equals(selectedColor.toLowerCase())).findFirst().orElse(null);
                    System.out.println("\nYou have selected: " + Objects.requireNonNull(selectedApple).getName() + ", color: " + selectedApple.getColor() + ", id: " + selectedApple.getId());
                    hasSelected = true;
                } else {
                    System.out.println("\nYou have not selected any apple, please try again.");
                }
            } else {
                if (selectedApple.getWeight() <= 0) {
                    System.out.println("""
                        
                        The selected apple has been eaten completely.\
                        
                        Do you want to eat another apple?""");
                    if (yesOrNo()) {
                        selectedApple = null;
                        hasSelected = false;
                    } else {
                        System.out.println("\nThank you for your playing. See you next time.");
                        break;
                    }
                } else {
                    String input = sc.nextLine();
                    switch (input) {
                        case "cancel":
                            System.out.println("\nYou have canceled the operation. Have a nice day!");
                            break label;
                        case "list":
                            appleList.forEach(apple -> System.out.println("AppleAbstract name: " + apple.getName() + ", color: " + apple.getColor() + ", id: " + apple.getId()));
                            break;
                        case "register":
                            register();
                            break;
                        case "eat":
                            eat(selectedApple);
                            break;
                        case "description":
                            System.out.println(toDescription.apply(selectedApple));
                            break;
                        case "sum":
                            sumIds.accept(appleList);
                            break;
                        case "exist":
                            System.out.println("Test your entered id is contained in the list. ");
                            int id = sc.nextInt();
                            sc.nextLine();
                            if (idExists.test(id)) {
                                System.out.println("The id " + id + " is contained in the list.");
                            } else {
                                System.out.println("The id " + id + " is not contained in the list.");
                            }
                            break;
                        case "supply":
                            appleList.add(appleSupplier.get());
                            System.out.println("We supplied an apple. Automatically supplied apple's id is 0.");
                    }
                }
            }
        }
    }

    public static boolean yesOrNo () {
        while (true) {
            String input = sc.nextLine().toLowerCase();
            if ("y".equals(input) || "yes".equals(input)) return true;
            else if ("n".equals(input) || "no".equals(input)) return false;
            else {
                System.out.println("Please enter 'y' for yes or 'n' for no.");
            }
        }
    }

    public static void register () {
        System.out.println("\nEnter apple name and color.\nName >>>");
        String newName = sc.nextLine().toLowerCase();
        System.out.println("\nColor >>>");
        String newColor = sc.nextLine().toLowerCase();
        System.out.println("\nRegistering apple: " + newName);

        appleList.add(new Apple(newName, newColor, appleList.size() + 1));
    }

    public static void initialRegister () {
        Apple apple1 = new Apple("apple1", "red", 1);
        Apple apple2 = new Apple("apple2", "red", 2);
        Apple apple3 = new Apple("apple3", "yellow", 3);
        Apple apple4 = new Apple("apple4", "purple", 4);
        Apple apple5 = new Apple("apple5", "green", 5);

        appleList.add(apple1);
        appleList.add(apple2);
        appleList.add(apple3);
        appleList.add(apple4);
        appleList.add(apple5);
    }

    public static void eat (@NotNull Apple apple) {
        System.out.println("How many weights do you want to eat?");
        double weight = sc.nextDouble();
        sc.nextLine();
        apple.eaten(weight);
        System.out.println("\nYou have eaten " + weight + " grams of " + apple.getName() + ". Remaining weight: " + apple.getWeight() + " grams.");
    }
}
